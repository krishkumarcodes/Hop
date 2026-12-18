package com.showden.hop.privacy

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

data class FilterStats(
    val domainRuleCount: Int = 0,
    val pathRuleCount: Int = 0,
    val exceptionRuleCount: Int = 0,
    val cosmeticRuleCount: Int = 0,
    val usingRemoteLists: Boolean = false
)

data class CompiledFilterIndex(
    val blockedDomains: HashSet<String>,
    val blockedSubstrings: List<String>,
    val exceptionDomains: HashSet<String>,
    val exceptionSubstrings: List<String>,
    val globalCosmeticSelectors: List<String>,
    val domainCosmeticMap: Map<String, List<String>>,
    val domainExceptionCosmeticMap: Map<String, Set<String>>,
    val stats: FilterStats
)

/**
 * Pure-Kotlin EasyList & EasyPrivacy parser/matcher (network + cosmetic CSS hiding).
 * Unit-testable without Android framework dependencies.
 */
object AdBlockMatcher {

    fun emptyIndex(): CompiledFilterIndex = CompiledFilterIndex(
        blockedDomains = HashSet(),
        blockedSubstrings = emptyList(),
        exceptionDomains = HashSet(),
        exceptionSubstrings = emptyList(),
        globalCosmeticSelectors = emptyList(),
        domainCosmeticMap = emptyMap(),
        domainExceptionCosmeticMap = emptyMap(),
        stats = FilterStats()
    )

    fun compileRules(lines: List<String>, usingRemote: Boolean): CompiledFilterIndex {
        val blockedDomains = HashSet<String>(8192)
        val blockedSubstrings = ArrayList<String>(1024)
        val exceptionDomains = HashSet<String>(512)
        val exceptionSubstrings = ArrayList<String>(128)
        val globalCosmetic = LinkedHashSet<String>(512)
        val domainCosmetic = HashMap<String, MutableList<String>>(512)
        val domainCosmeticExceptions = HashMap<String, MutableSet<String>>(128)
        var cosmeticCount = 0

        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("!") || line.startsWith("[")) continue

            // Cosmetic hiding rules (##) and cosmetic exceptions (#@#)
            val exceptionIdx = line.indexOf("#@#")
            if (exceptionIdx >= 0) {
                val domainsPart = line.substring(0, exceptionIdx).trim()
                val selector = line.substring(exceptionIdx + 3).trim()
                if (isSafeCssSelector(selector) && domainsPart.isNotEmpty()) {
                    domainsPart.split(",").forEach { rawDomain ->
                        val d = rawDomain.trim().lowercase().removePrefix("www.")
                        if (d.isNotEmpty()) {
                            domainCosmeticExceptions.getOrPut(d) { HashSet() }.add(selector)
                        }
                    }
                }
                continue
            }

            // Skip extended/procedural cosmetic rules (#?# or #$#)
            if (line.contains("#?#") || line.contains("#$#")) continue

            val hideIdx = line.indexOf("##")
            if (hideIdx >= 0) {
                val domainsPart = line.substring(0, hideIdx).trim()
                val selector = line.substring(hideIdx + 2).trim()
                if (isSafeCssSelector(selector)) {
                    cosmeticCount++
                    if (domainsPart.isEmpty()) {
                        globalCosmetic.add(selector)
                    } else {
                        domainsPart.split(",").forEach { rawDomain ->
                            val d = rawDomain.trim().lowercase().removePrefix("www.")
                            if (d.isNotEmpty() && !d.startsWith("~")) {
                                domainCosmetic.getOrPut(d) { ArrayList() }.add(selector)
                            }
                        }
                    }
                }
                continue
            }

            // Network blocking & exception rules
            val isException = line.startsWith("@@")
            val ruleBody = (if (isException) line.substring(2) else line)
                .substringBefore("$")
                .trim()
            if (ruleBody.isEmpty()) continue

            if (ruleBody.startsWith("||")) {
                val clean = ruleBody.substring(2).trimEnd('^', '|', '*')
                if (!clean.contains("/") && !clean.contains("*") && clean.contains(".")) {
                    val host = clean.lowercase()
                    if (isException) exceptionDomains.add(host) else blockedDomains.add(host)
                } else if (clean.length >= 5 && !clean.contains("*")) {
                    val sub = clean.lowercase()
                    if (isException) exceptionSubstrings.add(sub) else blockedSubstrings.add(sub)
                }
            } else {
                val clean = ruleBody.trim('*').lowercase()
                if (clean.length >= 6 && !clean.contains("*")) {
                    if (isException) exceptionSubstrings.add(clean) else blockedSubstrings.add(clean)
                }
            }
        }

        // Also include built-in safe generic cosmetic selectors so common ad containers collapse cleanly
        val baselineSelectors = listOf(
            ".adsbygoogle",
            "ins.adsbygoogle",
            "div[id^=\"google_ads_iframe\"]",
            "iframe[src*=\"doubleclick.net\"]",
            "iframe[src*=\"googlesyndication.com\"]",
            "[data-ad-slot]",
            ".ad-banner",
            ".ad-container",
            ".sponsored-ad"
        )
        baselineSelectors.forEach { sel ->
            if (globalCosmetic.add(sel)) cosmeticCount++
        }

        return CompiledFilterIndex(
            blockedDomains = blockedDomains,
            blockedSubstrings = blockedSubstrings.distinct(),
            exceptionDomains = exceptionDomains,
            exceptionSubstrings = exceptionSubstrings.distinct(),
            globalCosmeticSelectors = globalCosmetic.take(450),
            domainCosmeticMap = domainCosmetic,
            domainExceptionCosmeticMap = domainCosmeticExceptions,
            stats = FilterStats(
                domainRuleCount = blockedDomains.size,
                pathRuleCount = blockedSubstrings.size,
                exceptionRuleCount = exceptionDomains.size + exceptionSubstrings.size,
                cosmeticRuleCount = cosmeticCount,
                usingRemoteLists = usingRemote
            )
        )
    }

    fun shouldBlock(
        index: CompiledFilterIndex,
        allowlistedHosts: Set<String>,
        requestUrl: String,
        pageHost: String?,
        isMainFrame: Boolean
    ): Boolean {
        if (isMainFrame) return false
        val normalizedPageHost = pageHost?.lowercase()?.removePrefix("www.") ?: ""
        if (normalizedPageHost.isNotEmpty() && allowlistedHosts.contains(normalizedPageHost)) {
            return false
        }

        val host = extractHostFast(requestUrl) ?: return false
        if (normalizedPageHost.isNotEmpty() && (host == normalizedPageHost || host.endsWith(".$normalizedPageHost"))) {
            return false
        }

        val lowerUrl = requestUrl.lowercase()
        if (matchesDomainHierarchy(host, index.exceptionDomains)) return false
        for (ex in index.exceptionSubstrings) {
            if (lowerUrl.contains(ex)) return false
        }

        if (matchesDomainHierarchy(host, index.blockedDomains)) return true
        for (sub in index.blockedSubstrings) {
            if (lowerUrl.contains(sub)) return true
        }
        return false
    }

    fun buildCosmeticCssForHost(
        index: CompiledFilterIndex,
        allowlistedHosts: Set<String>,
        pageHost: String?
    ): String {
        val normalizedHost = pageHost?.lowercase()?.removePrefix("www.") ?: ""
        if (normalizedHost.isNotEmpty() && allowlistedHosts.contains(normalizedHost)) return ""

        val exceptions = HashSet<String>()
        val specificSelectors = LinkedHashSet<String>()

        var cursor = normalizedHost
        while (cursor.isNotEmpty()) {
            index.domainExceptionCosmeticMap[cursor]?.let { exceptions.addAll(it) }
            index.domainCosmeticMap[cursor]?.let { specificSelectors.addAll(it) }
            val dot = cursor.indexOf('.')
            if (dot < 0) break
            cursor = cursor.substring(dot + 1)
        }

        val combined = ArrayList<String>(index.globalCosmeticSelectors.size + specificSelectors.size)
        for (sel in index.globalCosmeticSelectors) {
            if (!exceptions.contains(sel)) combined.add(sel)
        }
        for (sel in specificSelectors) {
            if (!exceptions.contains(sel)) combined.add(sel)
        }
        if (combined.isEmpty()) return ""

        // Emit valid CSS chunks (browsers ignore invalid chunk if any selector breaks, so group in small batches)
        return combined.chunked(40).joinToString("\n") { chunk ->
            "${chunk.joinToString(",")}{display:none !important;visibility:hidden !important;}"
        }
    }

    fun extractHostFast(url: String): String? =
        runCatching { URI(url).host?.lowercase()?.takeIf { it.isNotBlank() } }.getOrNull()

    private fun isSafeCssSelector(selector: String): Boolean {
        if (selector.isBlank() || selector.length > 180) return false
        if (selector.contains("{") || selector.contains("}") || selector.contains("<") || selector.contains(">")) {
            return false
        }
        // Reject Adblock-specific pseudo-selectors invalid in standard WebView CSS
        if (selector.contains(":-abp-") || selector.contains(":has-text") || selector.contains(":xpath")) {
            return false
        }
        return true
    }

    private fun matchesDomainHierarchy(host: String, domainSet: HashSet<String>): Boolean {
        var current = host
        while (current.isNotEmpty()) {
            if (domainSet.contains(current)) return true
            val dot = current.indexOf('.')
            if (dot < 0) break
            current = current.substring(dot + 1)
        }
        return false
    }
}

/**
 * Layered EasyList & EasyPrivacy engine:
 * 1) Off-main-thread network blocking
 * 2) Cosmetic CSS element hiding
 */
class AdBlockEngine(
    private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val indexRef = AtomicReference(AdBlockMatcher.emptyIndex())

    @Volatile
    private var allowlistedHosts: Set<String> = emptySet()

    fun updateAllowlistedHosts(hosts: Collection<String>) {
        allowlistedHosts = hosts.map { it.lowercase().removePrefix("www.") }.toHashSet()
    }

    fun getStats(): FilterStats = indexRef.get().stats

    suspend fun loadFiltersOffMainThread() = withContext(Dispatchers.Default) {
        val filterDir = File(context.filesDir, "filters")
        val remoteEasyList = File(filterDir, "easylist.txt")
        val remoteEasyPrivacy = File(filterDir, "easyprivacy.txt")
        val hasRemote = remoteEasyList.exists() && remoteEasyPrivacy.exists() &&
            remoteEasyList.length() > 1024 && remoteEasyPrivacy.length() > 1024

        val lines = ArrayList<String>(4096)
        if (hasRemote) {
            runCatching { remoteEasyList.bufferedReader().useLines { lines.addAll(it) } }
            runCatching { remoteEasyPrivacy.bufferedReader().useLines { lines.addAll(it) } }
        }

        if (lines.isEmpty()) {
            loadAssetLines("filters/easylist_core.txt", lines)
            loadAssetLines("filters/easyprivacy_core.txt", lines)
        }

        val compiled = AdBlockMatcher.compileRules(lines, usingRemote = hasRemote)
        indexRef.set(compiled)
    }

    suspend fun updateRemoteLists(): Result<FilterStats> = withContext(Dispatchers.IO) {
        runCatching {
            val filterDir = File(context.filesDir, "filters").apply { mkdirs() }
            val easyListBody = fetchText("https://easylist.to/easylist/easylist.txt")
            val easyPrivacyBody = fetchText("https://easylist.to/easylist/easyprivacy.txt")

            File(filterDir, "easylist.txt").writeText(easyListBody)
            File(filterDir, "easyprivacy.txt").writeText(easyPrivacyBody)

            loadFiltersOffMainThread()
            indexRef.get().stats
        }
    }

    private fun fetchText(url: String): String {
        val client = httpClient.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "HOP-Browser/4.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code} fetching $url")
            return response.body?.string() ?: error("Empty filter response from $url")
        }
    }

    private fun loadAssetLines(path: String, out: MutableList<String>) {
        runCatching {
            context.assets.open(path).use { input ->
                BufferedReader(InputStreamReader(input)).useLines { seq ->
                    out.addAll(seq)
                }
            }
        }
    }

    fun shouldBlock(requestUrl: String, pageHost: String?, isMainFrame: Boolean): Boolean =
        AdBlockMatcher.shouldBlock(indexRef.get(), allowlistedHosts, requestUrl, pageHost, isMainFrame)

    fun getCosmeticCssForHost(pageHost: String?): String =
        AdBlockMatcher.buildCosmeticCssForHost(indexRef.get(), allowlistedHosts, pageHost)
}
