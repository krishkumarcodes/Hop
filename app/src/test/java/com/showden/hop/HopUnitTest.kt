package com.showden.hop

import com.showden.hop.browser.SecurityHardening
import com.showden.hop.data.backup.BackupExporter
import com.showden.hop.data.db.BookmarkEntity
import com.showden.hop.data.prefs.DnsPreset
import com.showden.hop.data.prefs.HeroStyle
import com.showden.hop.data.prefs.HopSettings
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.data.prefs.SpeedDialStyle
import com.showden.hop.data.prefs.TabViewMode
import com.showden.hop.data.prefs.TorBridgeMode
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.domain.commands.HopAction
import com.showden.hop.domain.userscripts.UserscriptMatcher
import com.showden.hop.privacy.AdBlockMatcher
import com.showden.hop.route.RouteState
import com.showden.hop.route.RouteStatus
import com.showden.hop.ui.theme.HopThemeId
import com.showden.hop.ui.theme.contrastRatio
import com.showden.hop.ui.theme.generateFullThemeFromSeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HopUnitTest {

    @Test
    fun `all 12 built-in search bangs produce valid result urls`() {
        val expectedBangs = listOf("g", "d", "b", "s", "q", "e", "m", "ma", "w", "yt", "gh", "wiki")
        expectedBangs.forEach { bang ->
            val action = CommandParser.parseInput(
                rawInput = "!$bang hello world",
                engines = BuiltInData.defaultSearchEngines,
                defaultEngineId = "ddg",
                httpsFirst = true
            )
            assertTrue("Bang !$bang should navigate", action is HopAction.Navigate)
            val nav = action as HopAction.Navigate
            assertTrue("URL should be https: ${nav.url}", nav.url.startsWith("https://"))
            assertTrue("URL should contain encoded query: ${nav.url}", nav.url.contains("hello+world"))
        }
    }

    @Test
    fun `all v3 colon commands parse accurately and removed sessions command falls back to help`() {
        assertEquals(HopAction.NewTab, CommandParser.parseInput(":new", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.NewPrivateTab, CommandParser.parseInput(":private", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.CloseTab, CommandParser.parseInput(":close", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenTabs, CommandParser.parseInput(":tabs", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenThemeStudio, CommandParser.parseInput(":studio", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenStats, CommandParser.parseInput(":stats", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenTrail, CommandParser.parseInput(":trail", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenRouteSettings, CommandParser.parseInput(":route", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenRouteSettings, CommandParser.parseInput(":tor", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenRouteSettings, CommandParser.parseInput(":dns", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ToggleSplitView, CommandParser.parseInput(":split", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ToggleFocusMode, CommandParser.parseInput(":focus", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenHistory, CommandParser.parseInput(":hist", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenBookmarks, CommandParser.parseInput(":bm", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenDownloads, CommandParser.parseInput(":dl", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.FindInPage("kotlin"), CommandParser.parseInput(":find kotlin", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ToggleReader, CommandParser.parseInput(":read", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ToggleDesktop, CommandParser.parseInput(":desk", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ToggleForceDark, CommandParser.parseInput(":dark", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.SwitchTheme("paper"), CommandParser.parseInput(":theme paper", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ClearDataPrompt, CommandParser.parseInput(":clear", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ShowQr, CommandParser.parseInput(":qr", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenQrScan, CommandParser.parseInput(":scan", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.SharePage, CommandParser.parseInput(":share", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.SavePdf, CommandParser.parseInput(":pdf", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.OpenSecuritySettings, CommandParser.parseInput(":security", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ToggleMuteTab, CommandParser.parseInput(":mute", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.PanicShredPrivate, CommandParser.parseInput(":shred", BuiltInData.defaultSearchEngines, "ddg", true))
        assertEquals(HopAction.ShowHelp, CommandParser.parseInput(":help", BuiltInData.defaultSearchEngines, "ddg", true))
        // Sessions feature removed in v3
        assertEquals(HopAction.ShowHelp, CommandParser.parseInput(":sessions", BuiltInData.defaultSearchEngines, "ddg", true))
    }

    @Test
    fun `path breadcrumbs and host extraction parse clean urls`() {
        val crumbs = CommandParser.parseBreadcrumbs("https://en.wikipedia.org/wiki/Kotlin", isPrivate = false)
        assertEquals("~", crumbs[0].label)
        assertEquals(BuiltInData.START_URL, crumbs[0].targetUrl)
        assertEquals("en.wikipedia.org", crumbs[1].label)
        assertEquals("https://en.wikipedia.org", crumbs[1].targetUrl)
        assertEquals("wiki", crumbs[2].label)
        assertEquals("https://en.wikipedia.org/wiki", crumbs[2].targetUrl)
        assertEquals("Kotlin", crumbs[3].label)
        assertEquals("en.wikipedia.org", CommandParser.extractHost("https://en.wikipedia.org/wiki/Kotlin"))
    }

    @Test
    fun `adblock engine handles network rules exceptions and cosmetic hiding rules`() {
        val rules = listOf(
            "! comment line",
            "||doubleclick.net^",
            "||ads.tracker.example^",
            "@@||safe.tracker.example^",
            "##.promo-banner-box",
            "example.org##.sidebar-promo",
            "example.org#@#.promo-banner-box"
        )
        val compiled = AdBlockMatcher.compileRules(rules, usingRemote = false)

        // Third-party tracker blocked on subresource
        assertTrue(
            AdBlockMatcher.shouldBlock(
                index = compiled,
                allowlistedHosts = emptySet(),
                requestUrl = "https://ad.doubleclick.net/pixel.js",
                pageHost = "news.example.org",
                isMainFrame = false
            )
        )
        // Main frame navigation is never blocked
        assertFalse(
            AdBlockMatcher.shouldBlock(
                index = compiled,
                allowlistedHosts = emptySet(),
                requestUrl = "https://ad.doubleclick.net/index.html",
                pageHost = "doubleclick.net",
                isMainFrame = true
            )
        )
        // Exception rule exempts domain
        assertFalse(
            AdBlockMatcher.shouldBlock(
                index = compiled,
                allowlistedHosts = emptySet(),
                requestUrl = "https://safe.tracker.example/ping.js",
                pageHost = "news.example.org",
                isMainFrame = false
            )
        )
        // Site allowlist bypasses blocking
        assertFalse(
            AdBlockMatcher.shouldBlock(
                index = compiled,
                allowlistedHosts = setOf("news.example.org"),
                requestUrl = "https://ads.tracker.example/script.js",
                pageHost = "www.news.example.org",
                isMainFrame = false
            )
        )

        // Cosmetic CSS: domain selector applies, #@#.promo-banner-box exception excludes it on example.org
        val cssForExample = AdBlockMatcher.buildCosmeticCssForHost(compiled, emptySet(), "www.example.org")
        assertTrue(cssForExample.contains(".sidebar-promo"))
        assertFalse(cssForExample.contains(".promo-banner-box"))

        // Other domain still receives global cosmetic selector
        val cssForOther = AdBlockMatcher.buildCosmeticCssForHost(compiled, emptySet(), "other.site")
        assertTrue(cssForOther.contains(".promo-banner-box"))

        // Allowlisted domain gets empty cosmetic CSS
        assertEquals("", AdBlockMatcher.buildCosmeticCssForHost(compiled, setOf("example.org"), "example.org"))
    }

    @Test
    fun `route presets and ui preference enums match v3 spec`() {
        assertEquals(listOf(DnsPreset.CLOUDFLARE, DnsPreset.QUAD9, DnsPreset.ADGUARD), DnsPreset.entries)
        assertEquals(listOf(RouteMode.DIRECT, RouteMode.SECURE_DNS, RouteMode.TOR), RouteMode.entries)
        assertEquals(listOf(TorBridgeMode.NONE, TorBridgeMode.SNOWFLAKE, TorBridgeMode.OBFS4), TorBridgeMode.entries)
        assertEquals(4, RouteStatus.entries.size)

        // Legacy "ps" maps to LIST; default/stack maps to CARDS
        assertEquals(TabViewMode.LIST, TabViewMode.fromId("ps"))
        assertEquals(TabViewMode.LIST, TabViewMode.fromId("list"))
        assertEquals(TabViewMode.CARDS, TabViewMode.fromId("cards"))
        assertEquals(TabViewMode.CARDS, TabViewMode.fromId("stack"))

        assertEquals(6, HeroStyle.entries.size)
        assertEquals(3, SpeedDialStyle.entries.size)
    }

    @Test
    fun `userscript pattern matcher restricts execution to matched sites`() {
        assertTrue(UserscriptMatcher.matches("*://*.wikipedia.org/*", "https://en.wikipedia.org/wiki/Kotlin"))
        assertFalse(UserscriptMatcher.matches("*://*.wikipedia.org/*", "https://example.com/wiki/Kotlin"))
        assertTrue(UserscriptMatcher.matches("*://*/*", "https://news.ycombinator.com"))
    }

    @Test
    fun `netscape html bookmarks round-trip cleanly`() {
        val bookmarks = listOf(
            BookmarkEntity(title = "Kotlin Docs", url = "https://kotlinlang.org", folder = "dev"),
            BookmarkEntity(title = "Wikipedia", url = "https://en.wikipedia.org", folder = "default")
        )
        val html = BackupExporter.exportBookmarksHtml(bookmarks)
        val parsedHtml = BackupExporter.importBookmarksHtml(html)
        assertEquals(2, parsedHtml.size)
        assertEquals("https://kotlinlang.org", parsedHtml[0].url)
        assertEquals("dev", parsedHtml[0].folder)
        assertEquals("https://en.wikipedia.org", parsedHtml[1].url)
        assertEquals("default", parsedHtml[1].folder)
    }

    @Test
    fun `all 12 themes resolve and custom theme generator meets contrast`() {
        assertEquals(12, HopThemeId.entries.size)
        assertEquals(HopThemeId.PAPER, HopThemeId.fromId("paper"))
        assertEquals(HopThemeId.NORD_FROST, HopThemeId.fromId("nord"))
        assertEquals(HopThemeId.AMOLED, HopThemeId.fromId("amoled"))
        assertEquals(HopThemeId.SEPIA_DESK, HopThemeId.fromId("sepia"))
        assertEquals(HopThemeId.PLUM_NIGHT, HopThemeId.fromId("plum"))
        assertEquals(HopThemeId.COBALT, HopThemeId.fromId("cobalt"))
        assertEquals(HopThemeId.OXIDE_RED, HopThemeId.fromId("oxide"))

        val darkSpec = generateFullThemeFromSeed("#5D9CEC", forceLight = false, name = "testDark")
        assertTrue(contrastRatio(darkSpec.onBackground, darkSpec.background) >= 4.5f)
        assertTrue(contrastRatio(darkSpec.accent, darkSpec.background) >= 4.2f)

        val lightSpec = generateFullThemeFromSeed("#C85038", forceLight = true, name = "testLight")
        assertTrue(contrastRatio(lightSpec.onBackground, lightSpec.background) >= 4.5f)
        assertTrue(contrastRatio(lightSpec.accent, lightSpec.background) >= 3.6f)
    }

    @Test
    fun `chromium security hardening validators and posture scoring work properly`() {
        assertTrue(SecurityHardening.isIncomingUriSafe("https://example.org/path"))
        assertTrue(SecurityHardening.isIncomingUriSafe("http://localhost:8080"))
        assertFalse(SecurityHardening.isIncomingUriSafe("javascript:alert(1)"))
        assertFalse(SecurityHardening.isIncomingUriSafe("file:///data/user/0/secret"))

        assertTrue(SecurityHardening.isLocalOrPrivateHost("127.0.0.1"))
        assertTrue(SecurityHardening.isLocalOrPrivateHost("192.168.1.10"))
        assertTrue(SecurityHardening.isLocalOrPrivateHost("localhost"))
        assertFalse(SecurityHardening.isLocalOrPrivateHost("example.com"))

        assertEquals("https://example.com/a", SecurityHardening.upgradeToHttps("http://example.com/a"))

        val defaultPosture = SecurityHardening.computeSecurityPosture(HopSettings(), RouteState())
        assertTrue("Default v4 posture should be hardened (>= 75)", defaultPosture.score >= 75)

        val torStrictPosture = SecurityHardening.computeSecurityPosture(
            HopSettings(strictHttpsOnly = true),
            RouteState(mode = RouteMode.TOR, status = RouteStatus.CONNECTED, statusMessage = "Tor ready")
        )
        assertEquals(100, torStrictPosture.score)
        assertEquals("FORTRESS", torStrictPosture.gradeLabel)

        val script = SecurityHardening.antiFingerprintScript(enableGpc = true, enableAntiFingerprint = true, blockWebRtcLeaks = true)
        assertTrue(script.contains("globalPrivacyControl"))
        assertTrue(script.contains("RTCPeerConnection"))
    }
}
