package com.showden.hop.domain.commands

import android.net.Uri
import android.util.Patterns
import com.showden.hop.data.db.SearchEngineEntity
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class CommandSpec(
    val command: String,
    val syntax: String,
    val description: String
)

data class PathBreadcrumb(
    val label: String,
    val targetUrl: String
)

sealed interface HopAction {
    data class Navigate(val url: String) : HopAction
    data object NewTab : HopAction
    data object NewPrivateTab : HopAction
    data object CloseTab : HopAction
    data object OpenTabs : HopAction
    data object OpenHistory : HopAction
    data object OpenBookmarks : HopAction
    data object OpenDownloads : HopAction
    data class FindInPage(val query: String) : HopAction
    data object ToggleReader : HopAction
    data object ToggleDesktop : HopAction
    data object ToggleForceDark : HopAction
    data object ToggleSplitView : HopAction
    data object ToggleFocusMode : HopAction
    data object OpenThemeStudio : HopAction
    data object OpenStats : HopAction
    data object OpenTrail : HopAction
    data object OpenRouteSettings : HopAction
    data object OpenQrScan : HopAction
    data class SwitchTheme(val themeName: String) : HopAction
    data object ClearDataPrompt : HopAction
    data object ShowQr : HopAction
    data object SharePage : HopAction
    data object SavePdf : HopAction
    data object PanicShredPrivate : HopAction
    data object ToggleMuteTab : HopAction
    data object OpenSecuritySettings : HopAction
    data object ShowHelp : HopAction
}

object CommandParser {

    val allCommands = listOf(
        CommandSpec(":new", ":new", "open a new tab"),
        CommandSpec(":private", ":private", "open a private tab"),
        CommandSpec(":close", ":close", "close the current tab"),
        CommandSpec(":tabs", ":tabs", "open tab overview"),
        CommandSpec(":split", ":split", "toggle split view"),
        CommandSpec(":focus", ":focus", "toggle focus mode"),
        CommandSpec(":trail", ":trail", "show current tab tree trail"),
        CommandSpec(":hist", ":hist", "open browsing history"),
        CommandSpec(":bm", ":bm", "open bookmarks"),
        CommandSpec(":dl", ":dl", "open downloads"),
        CommandSpec(":find", ":find <text>", "find text on the current page"),
        CommandSpec(":read", ":read", "toggle reader mode"),
        CommandSpec(":desk", ":desk", "toggle desktop site"),
        CommandSpec(":dark", ":dark", "toggle force dark page"),
        CommandSpec(":theme", ":theme <name>", "switch theme (ink, paper, amoled, amber, rose, navy, mono, nord, sepia, plum, cobalt, oxide)"),
        CommandSpec(":studio", ":studio", "open theme studio"),
        CommandSpec(":route", ":route", "open route & dns / tor settings"),
        CommandSpec(":security", ":security", "open chromium security & ssl audit"),
        CommandSpec(":mute", ":mute", "mute or unmute active tab audio"),
        CommandSpec(":shred", ":shred", "panic-shred all private tabs & session data"),
        CommandSpec(":stats", ":stats", "view stats.today details"),
        CommandSpec(":clear", ":clear", "clear browsing data"),
        CommandSpec(":qr", ":qr", "show QR code for current page"),
        CommandSpec(":scan", ":scan", "scan a QR code"),
        CommandSpec(":share", ":share", "share current page URL"),
        CommandSpec(":pdf", ":pdf", "save current page as PDF"),
        CommandSpec(":help", ":help", "list all commands & bangs")
    )

    fun parseInput(
        rawInput: String,
        engines: List<SearchEngineEntity>,
        defaultEngineId: String,
        httpsFirst: Boolean
    ): HopAction {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return HopAction.Navigate(BuiltInData.START_URL)

        if (trimmed.startsWith(":")) {
            return parseColonCommand(trimmed)
        }

        val tokens = trimmed.split(Regex("\\s+"))
        val bangToken = tokens.firstOrNull { it.startsWith("!") && it.length > 1 }
        if (bangToken != null) {
            val bangCode = bangToken.substring(1).lowercase()
            val matchedEngine = engines.firstOrNull { it.bang.equals(bangCode, ignoreCase = true) }
            if (matchedEngine != null) {
                val query = tokens.filterNot { it === bangToken }.joinToString(" ").trim()
                val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.toString())
                val target = matchedEngine.urlTemplate.replace("%s", encoded)
                return HopAction.Navigate(target)
            }
        }

        if (trimmed.equals("hop://start", ignoreCase = true) || trimmed.equals("about:blank", ignoreCase = true)) {
            return HopAction.Navigate(BuiltInData.START_URL)
        }

        if (looksLikeUrl(trimmed)) {
            val normalized = normalizeUrl(trimmed, httpsFirst)
            return HopAction.Navigate(normalized)
        }

        val engine = engines.firstOrNull { it.id == defaultEngineId }
            ?: engines.firstOrNull()
            ?: BuiltInData.defaultSearchEngines.first()
        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.toString())
        return HopAction.Navigate(engine.urlTemplate.replace("%s", encoded))
    }

    private fun parseColonCommand(trimmed: String): HopAction {
        val parts = trimmed.split(Regex("\\s+"), limit = 2)
        val cmd = parts[0].lowercase()
        val arg = parts.getOrNull(1)?.trim().orEmpty()

        return when (cmd) {
            ":new", ":n", ":tab" -> HopAction.NewTab
            ":private", ":p", ":priv", ":incognito" -> HopAction.NewPrivateTab
            ":close", ":q", ":c" -> HopAction.CloseTab
            ":tabs", ":t" -> HopAction.OpenTabs
            ":split" -> HopAction.ToggleSplitView
            ":focus" -> HopAction.ToggleFocusMode
            ":trail" -> HopAction.OpenTrail
            ":hist", ":history", ":h" -> HopAction.OpenHistory
            ":bm", ":bookmarks", ":b" -> HopAction.OpenBookmarks
            ":dl", ":downloads", ":d" -> HopAction.OpenDownloads
            ":find", ":f" -> HopAction.FindInPage(arg)
            ":read", ":r", ":reader" -> HopAction.ToggleReader
            ":desk", ":desktop" -> HopAction.ToggleDesktop
            ":dark" -> HopAction.ToggleForceDark
            ":theme" -> HopAction.SwitchTheme(arg)
            ":studio", ":themes" -> HopAction.OpenThemeStudio
            ":route", ":tor", ":dns" -> HopAction.OpenRouteSettings
            ":security", ":sec", ":ssl" -> HopAction.OpenSecuritySettings
            ":mute", ":m" -> HopAction.ToggleMuteTab
            ":shred", ":panic" -> HopAction.PanicShredPrivate
            ":stats" -> HopAction.OpenStats
            ":clear" -> HopAction.ClearDataPrompt
            ":qr" -> HopAction.ShowQr
            ":scan" -> HopAction.OpenQrScan
            ":share" -> HopAction.SharePage
            ":pdf", ":print" -> HopAction.SavePdf
            ":help", ":?" -> HopAction.ShowHelp
            else -> HopAction.ShowHelp
        }
    }

    fun looksLikeUrl(input: String): Boolean {
        if (input.contains(" ")) return false
        val lower = input.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) return true
        if (lower.startsWith("localhost") && (lower == "localhost" || lower.startsWith("localhost:") || lower.startsWith("localhost/"))) {
            return true
        }
        if (Patterns.WEB_URL.matcher(input).matches()) return true
        val hostPart = input.substringBefore("/").substringBefore("?").substringBefore(":")
        return hostPart.contains(".") && !hostPart.startsWith(".") && !hostPart.endsWith(".") && hostPart.length >= 4
    }

    fun normalizeUrl(input: String, httpsFirst: Boolean): String {
        val lower = input.lowercase()
        return when {
            lower.startsWith("http://") || lower.startsWith("https://") -> input
            lower.startsWith("localhost") || lower.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+.*")) -> "http://$input"
            httpsFirst -> "https://$input"
            else -> "http://$input"
        }
    }

    fun formatAddressDisplay(url: String?, isPrivate: Boolean): String {
        if (url.isNullOrBlank() || url == BuiltInData.START_URL) {
            return if (isPrivate) "private ~/start" else "~/start"
        }
        val uri = runCatching { Uri.parse(url) }.getOrNull()
        val host = uri?.host?.removePrefix("www.")?.takeIf { it.isNotBlank() } ?: url
        val prefix = if (isPrivate) "private ~/" else "~/"
        return "$prefix$host"
    }

    /**
     * Parses any URL into tappable path-style breadcrumbs:
     * `~` (start) / `site` (origin) / `section` ...
     * Uses java.net.URI cleanly so unit tests on JVM also pass without Android Uri mocks.
     */
    fun parseBreadcrumbs(url: String?, isPrivate: Boolean = false): List<PathBreadcrumb> {
        val homeLabel = if (isPrivate) "priv:~" else "~"
        if (url.isNullOrBlank() || url == BuiltInData.START_URL) {
            return listOf(PathBreadcrumb(homeLabel, BuiltInData.START_URL), PathBreadcrumb("start", BuiltInData.START_URL))
        }
        val parsed = runCatching { URI(url) }.getOrNull()
        val scheme = parsed?.scheme?.takeIf { it.isNotBlank() } ?: "https"
        val host = parsed?.host?.removePrefix("www.")?.takeIf { it.isNotBlank() }
            ?: return listOf(PathBreadcrumb(homeLabel, BuiltInData.START_URL), PathBreadcrumb(url.take(28), url))
        val portSuffix = if (parsed.port > 0 && parsed.port != 80 && parsed.port != 443) ":${parsed.port}" else ""
        val origin = "$scheme://${parsed.host}$portSuffix"

        val result = ArrayList<PathBreadcrumb>()
        result.add(PathBreadcrumb(homeLabel, BuiltInData.START_URL))
        result.add(PathBreadcrumb(host, origin))

        val segments = parsed.path?.split("/")?.filter { it.isNotBlank() }.orEmpty()
        var accum = origin
        segments.take(3).forEachIndexed { idx, seg ->
            accum = "$accum/$seg"
            val target = if (idx == segments.lastIndex && !parsed.query.isNullOrBlank()) "$accum?${parsed.query}" else accum
            result.add(PathBreadcrumb(seg.take(18), target))
        }
        if (segments.size > 3) {
            result.add(PathBreadcrumb("…/${segments.last().take(12)}", url))
        }
        return result
    }

    fun extractHost(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return runCatching {
            URI(url).host?.lowercase().orEmpty()
        }.getOrElse {
            runCatching { Uri.parse(url).host?.lowercase().orEmpty() }.getOrDefault("")
        }
    }
}
