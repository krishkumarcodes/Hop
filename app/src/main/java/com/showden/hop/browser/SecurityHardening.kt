package com.showden.hop.browser

import android.content.Intent
import android.net.Uri
import android.net.http.SslCertificate
import android.os.Build
import com.showden.hop.data.prefs.HopSettings
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.route.RouteState
import com.showden.hop.route.RouteStatus
import java.net.InetAddress
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

data class SslCertDetails(
    val subjectCn: String = "",
    val issuerOrg: String = "",
    val issuedByCn: String = "",
    val validFrom: String = "",
    val validTo: String = "",
    val sha256Fingerprint: String = "",
    val isTrusted: Boolean = true
)

data class SecurityAuditCheck(
    val id: String,
    val title: String,
    val summary: String,
    val enabled: Boolean,
    val weight: Int,
    val prefKey: String? = null
)

data class SecurityPostureSummary(
    val score: Int,
    val gradeLabel: String,
    val checks: List<SecurityAuditCheck>
)

/**
 * Chromium-inspired security & privacy hardening helpers (Vanadium / Cromite / Brave parity):
 * - X.509 certificate metadata & SHA-256 fingerprint extraction
 * - Strict intent:// URI & incoming ACTION_VIEW sanitization
 * - WebRTC & fingerprinting guardrails
 * - Real-time Security Posture scoring
 */
object SecurityHardening {

    private val blockedSchemes = setOf(
        "file", "content", "javascript", "data", "blob", "about", "vbscript", "android-app"
    )

    fun extractSslCertDetails(cert: SslCertificate?): SslCertDetails? {
        if (cert == null) return null
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val subjectCn = cert.issuedTo?.cName?.takeIf { it.isNotBlank() }
            ?: cert.issuedTo?.dName?.take(48).orEmpty()
        val issuerOrg = cert.issuedBy?.oName?.takeIf { it.isNotBlank() }
            ?: cert.issuedBy?.cName?.takeIf { it.isNotBlank() }
            ?: "Verified CA"
        val issuedByCn = cert.issuedBy?.cName.orEmpty()
        val validFrom = runCatching { cert.validNotBeforeDate?.let { fmt.format(it) }.orEmpty() }.getOrDefault("")
        val validTo = runCatching { cert.validNotAfterDate?.let { fmt.format(it) }.orEmpty() }.getOrDefault("")

        val fingerprint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                cert.x509Certificate?.encoded?.let { der ->
                    val digest = MessageDigest.getInstance("SHA-256").digest(der)
                    digest.joinToString(":") { "%02X".format(it) }
                }.orEmpty()
            }.getOrDefault("")
        } else {
            ""
        }

        return SslCertDetails(
            subjectCn = subjectCn,
            issuerOrg = issuerOrg,
            issuedByCn = issuedByCn,
            validFrom = validFrom,
            validTo = validTo,
            sha256Fingerprint = fingerprint,
            isTrusted = true
        )
    }

    /**
     * Parses external `intent://` or custom-scheme URIs strictly following Chromium external navigation safeguards:
     * - Strips explicit component, selector, bounds, and clipData to prevent intent hijacking
     * - Adds CATEGORY_BROWSABLE
     * - Prevents launching back into this browser's own package
     * - Rejects privileged/script schemes
     */
    fun sanitizeExternalIntent(appPackageName: String, uri: Uri): Intent? {
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme.isBlank() || scheme in blockedSchemes) return null

        val parsed: Intent = if (scheme == "intent") {
            val raw = runCatching {
                Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
            }.getOrNull() ?: return null
            val parsedScheme = raw.data?.scheme?.lowercase()
            if (parsedScheme != null && parsedScheme in blockedSchemes) return null
            raw
        } else {
            Intent(Intent.ACTION_VIEW, uri)
        }

        // Reject targeting internal app components or our own package
        val targetPkg = parsed.`package` ?: parsed.component?.packageName
        if (!targetPkg.isNullOrBlank() && targetPkg.equals(appPackageName, ignoreCase = true)) {
            return null
        }

        parsed.component = null
        parsed.selector = null
        parsed.sourceBounds = null
        parsed.clipData = null
        parsed.addCategory(Intent.CATEGORY_BROWSABLE)
        parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return parsed
    }

    fun extractSafeFallbackUrl(uri: Uri): String? {
        if (!uri.scheme.equals("intent", ignoreCase = true)) return null
        val intent = runCatching { Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME) }.getOrNull()
            ?: return null
        val fallback = intent.getStringExtra("browser_fallback_url")?.trim() ?: return null
        return fallback.takeIf { isIncomingUriSafe(it) }
    }

    /**
     * Validates external `ACTION_VIEW` URLs before opening inside a tab.
     */
    fun isIncomingUriSafe(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val trimmed = rawUrl.trim()
        val lower = trimmed.lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    fun isLocalOrPrivateHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase().trim('[', ']')
        if (h == "localhost" || h.endsWith(".local") || h.endsWith(".lan") || h == "::1") return true
        val addr = runCatching {
            if (h.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$"))) InetAddress.getByName(h) else null
        }.getOrNull() ?: return false
        return addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress
    }

    fun upgradeToHttps(httpUrl: String): String {
        return if (httpUrl.startsWith("http://", ignoreCase = true)) {
            "https://" + httpUrl.substring(7)
        } else {
            httpUrl
        }
    }

    /**
     * Lightweight Chromium-parity fingerprint & WebRTC mitigation script injected cleanly before page use.
     */
    fun antiFingerprintScript(
        enableGpc: Boolean,
        enableAntiFingerprint: Boolean,
        blockWebRtcLeaks: Boolean
    ): String {
        val sb = StringBuilder("(function(){try{")
        if (enableGpc) {
            sb.append(
                "if(!('globalPrivacyControl' in navigator)){" +
                    "Object.defineProperty(navigator,'globalPrivacyControl',{value:true,configurable:false});" +
                    "}"
            )
        }
        if (enableAntiFingerprint) {
            sb.append(
                "if(navigator.getBattery){navigator.getBattery=function(){return Promise.reject(new DOMException('Restricted','NotAllowedError'));};}" +
                    "try{Object.defineProperty(navigator,'hardwareConcurrency',{get:function(){return 4;}});}catch(e){}" +
                    "try{if('deviceMemory' in navigator){Object.defineProperty(navigator,'deviceMemory',{get:function(){return 4;}});}}catch(e){}"
            )
        }
        if (blockWebRtcLeaks) {
            sb.append(
                "var blockRtc=function(){throw new DOMException('WebRTC blocked by HOP Shield','NotAllowedError');};" +
                    "try{window.RTCPeerConnection=blockRtc;window.webkitRTCPeerConnection=blockRtc;window.mozRTCPeerConnection=blockRtc;}catch(e){}"
            )
        }
        sb.append("}catch(_){}})();")
        return sb.toString()
    }

    fun computeSecurityPosture(settings: HopSettings, routeState: RouteState): SecurityPostureSummary {
        val encryptedRouteActive = routeState.mode != RouteMode.DIRECT && routeState.status == RouteStatus.CONNECTED
        val checks = listOf(
            SecurityAuditCheck(
                id = "mixed_content",
                title = "block mixed content",
                summary = "deny insecure HTTP subresources on HTTPS pages",
                enabled = settings.blockMixedContent,
                weight = 16,
                prefKey = "block_mixed_content"
            ),
            SecurityAuditCheck(
                id = "https_first",
                title = "https-first upgrade",
                summary = "upgrade typed domains & guard cleartext",
                enabled = settings.httpsFirst,
                weight = 14,
                prefKey = "https_first"
            ),
            SecurityAuditCheck(
                id = "strict_https",
                title = "strict https-only gate",
                summary = "warn before loading any unencrypted http:// page",
                enabled = settings.strictHttpsOnly,
                weight = 10,
                prefKey = "strict_https_only"
            ),
            SecurityAuditCheck(
                id = "safe_browsing",
                title = "chromium safe browsing",
                summary = "screen phishing, malware & deceptive URLs",
                enabled = settings.safeBrowsingEnabled,
                weight = 12,
                prefKey = "safe_browsing"
            ),
            SecurityAuditCheck(
                id = "adblock",
                title = "easylist + easyprivacy shield",
                summary = "network & cosmetic tracker blocking",
                enabled = settings.adBlockEnabled,
                weight = 12,
                prefKey = "adblock_enabled"
            ),
            SecurityAuditCheck(
                id = "cookies_3p",
                title = "block third-party cookies",
                summary = "isolate cross-site storage & tracking tokens",
                enabled = settings.blockThirdPartyCookies,
                weight = 10,
                prefKey = "block_3p_cookies"
            ),
            SecurityAuditCheck(
                id = "gpc_headers",
                title = "sec-gpc & strip x-requested-with",
                summary = "send Do-Not-Sell signal and hide WebView app header",
                enabled = settings.globalPrivacyControl && settings.stripRequestedWith,
                weight = 8,
                prefKey = "global_privacy_control"
            ),
            SecurityAuditCheck(
                id = "fingerprint_webrtc",
                title = "anti-fingerprint & webrtc guard",
                summary = "clamp hardware entropy & block WebRTC IP leaks",
                enabled = settings.antiFingerprint && settings.blockWebRtcLeaks,
                weight = 8,
                prefKey = "anti_fingerprint"
            ),
            SecurityAuditCheck(
                id = "ext_app_prompt",
                title = "external intent gate",
                summary = "sanitize intent:// URIs & prompt before app handoff",
                enabled = settings.externalAppPrompt,
                weight = 5,
                prefKey = "external_app_prompt"
            ),
            SecurityAuditCheck(
                id = "encrypted_route",
                title = "encrypted route (doh / tor)",
                summary = if (encryptedRouteActive) routeState.statusMessage else "direct isp dns (enable in Route)",
                enabled = encryptedRouteActive,
                weight = 5,
                prefKey = null
            )
        )

        val score = checks.sumOf { if (it.enabled) it.weight else 0 }.coerceIn(0, 100)
        val grade = when {
            score >= 90 -> "FORTRESS"
            score >= 75 -> "HARDENED"
            score >= 55 -> "STANDARD"
            else -> "EXPOSED"
        }
        return SecurityPostureSummary(score = score, gradeLabel = grade, checks = checks)
    }
}
