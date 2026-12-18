package com.showden.hop

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.showden.hop.browser.SecurityHardening
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.privacy.AdBlockEngine
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HopRobolectricTest {

    @Test
    fun `app name and tagline match HOP branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("HOP", context.getString(R.string.app_name))
        assertEquals("type. hop. done.", context.getString(R.string.app_tagline))
    }

    @Test
    fun `adblock engine loads bundled lists and blocks trackers while respecting allowlist`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = AdBlockEngine(context, OkHttpClient())
        engine.loadFiltersOffMainThread()

        val stats = engine.getStats()
        assertTrue("Expected bundled rules loaded", stats.domainRuleCount > 20)

        assertTrue(engine.shouldBlock("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", "example.com", isMainFrame = false))
        assertTrue(engine.shouldBlock("https://www.google-analytics.com/analytics.js", "example.com", isMainFrame = false))
        // Never block main frame
        assertFalse(engine.shouldBlock("https://example.com/", "example.com", isMainFrame = true))
        // Respect per-site allowlist
        engine.updateAllowlistedHosts(listOf("example.com"))
        assertFalse(engine.shouldBlock("https://www.google-analytics.com/analytics.js", "example.com", isMainFrame = false))
    }

    @Test
    fun `url normalization respects httpsFirst setting`() {
        assertEquals("https://example.com", CommandParser.normalizeUrl("example.com", httpsFirst = true))
        assertEquals("http://example.com", CommandParser.normalizeUrl("example.com", httpsFirst = false))
        assertEquals("http://localhost:8080", CommandParser.normalizeUrl("localhost:8080", httpsFirst = true))
        assertEquals("~/example.com", CommandParser.formatAddressDisplay("https://www.example.com/test", isPrivate = false))
        assertEquals("private ~/example.com", CommandParser.formatAddressDisplay("https://www.example.com/test", isPrivate = true))
    }

    @Test
    fun `intent scheme sanitization strips components and blocks dangerous schemes`() {
        val blocked = SecurityHardening.sanitizeExternalIntent(
            "com.showden.hop",
            Uri.parse("file:///etc/passwd")
        )
        assertEquals(null, blocked)

        val selfTargeted = SecurityHardening.sanitizeExternalIntent(
            "com.showden.hop",
            Uri.parse("intent://example.com#Intent;scheme=https;package=com.showden.hop;end")
        )
        assertEquals(null, selfTargeted)

        val parsed = SecurityHardening.sanitizeExternalIntent(
            "com.showden.hop",
            Uri.parse("intent://meet.example.com/room#Intent;scheme=https;S.browser_fallback_url=https%3A%2F%2Fmeet.example.com%2Fweb;end")
        )
        assertTrue(parsed != null)
        assertTrue(parsed!!.categories?.contains(Intent.CATEGORY_BROWSABLE) == true)
        assertEquals(null, parsed.component)
        assertEquals(
            "https://meet.example.com/web",
            SecurityHardening.extractSafeFallbackUrl(Uri.parse("intent://meet.example.com/room#Intent;scheme=https;S.browser_fallback_url=https%3A%2F%2Fmeet.example.com%2Fweb;end"))
        )
    }
}
