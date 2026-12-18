package com.showden.hop.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.Message
import android.os.Parcel
import android.view.View
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SafeBrowsingResponse
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.ProfileStore
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.webkit.WebViewRenderProcess
import androidx.webkit.WebViewRenderProcessClient
import com.showden.hop.data.db.DiagnosticLogDao
import com.showden.hop.data.db.DiagnosticLogEntity
import com.showden.hop.data.db.SiteRuleEntity
import com.showden.hop.data.db.UserscriptEntity
import com.showden.hop.data.prefs.DataSaverImageMode
import com.showden.hop.data.prefs.HopPreferences
import com.showden.hop.data.prefs.HopSettings
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.domain.userscripts.UserscriptMatcher
import com.showden.hop.downloads.DownloadManagerEngine
import com.showden.hop.privacy.AdBlockEngine
import com.showden.hop.ui.theme.parseHexColorOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

data class BlockedRequestEntry(
    val host: String,
    val url: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class BrowsingDataSizes(
    val cacheBytes: Long = 0L,
    val cookiesBytes: Long = 0L,
    val siteStorageBytes: Long = 0L,
    val formDataBytes: Long = 0L
)

sealed interface TabErrorState {
    data class NetworkError(
        val code: Int,
        val description: String,
        val failingUrl: String,
        val kind: Kind
    ) : TabErrorState {
        enum class Kind { OFFLINE, DNS, TIMEOUT, CONNECTION, OTHER }
    }

    data class SslWarning(
        val url: String,
        val host: String,
        val reason: String
    ) : TabErrorState

    data class HttpsOnlyWarning(
        val url: String,
        val host: String
    ) : TabErrorState

    data class RendererCrash(val url: String) : TabErrorState

    data object WebViewUnavailable : TabErrorState
}

data class ExternalAppPrompt(
    val tabId: String,
    val intent: Intent,
    val targetLabel: String,
    val scheme: String,
    val fallbackUrl: String? = null
)

data class TabHistoryEntry(
    val index: Int,
    val title: String,
    val url: String,
    val isCurrent: Boolean
)

data class SitePermissionPrompt(
    val origin: String,
    val permissionType: String,
    val label: String,
    val onDecision: (allow: Boolean, remember: Boolean) -> Unit
)

interface WebViewCallbacks {
    fun onTabMetaChanged(
        tabId: String,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
        isLoading: Boolean,
        progress: Int
    )
    fun onCertUpdated(tabId: String, cert: SslCertDetails?)
    fun onVisitRecorded(tabId: String, title: String, url: String)
    fun onTrackerBlocked(tabId: String, blockedHost: String, requestUrl: String, estimatedBytes: Long)
    fun onPageLoadRecorded(tabId: String, url: String)
    fun onSiteThemeColorDetected(tabId: String, hexColor: String?)
    fun onLinkLongPressed(tabId: String, url: String, label: String)
    fun onTabError(tabId: String, error: TabErrorState?)
    fun onOpenNewTab(url: String, isPrivate: Boolean)
    fun onShowFileChooser(
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams
    )
    fun onEnterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onExitFullscreen()
    fun onFindResult(tabId: String, activeMatchOrdinal: Int, numberOfMatches: Int)
    fun onScrollChanged(tabId: String, deltaY: Int, scrollY: Int)
    fun onRequestSitePermission(prompt: SitePermissionPrompt)
    fun onConfirmExternalApp(prompt: ExternalAppPrompt)
    fun onThumbnailUpdated(tabId: String, path: String)
    fun onDownloadStarted(fileName: String)
    fun onOpenExternalScheme(intent: Intent)
}

class WebViewPool(
    private val context: Context,
    private val scope: CoroutineScope,
    private val adBlockEngine: AdBlockEngine,
    private val downloadEngine: DownloadManagerEngine,
    private val preferences: HopPreferences,
    private val diagnosticLogDao: DiagnosticLogDao,
    private val callbacks: WebViewCallbacks
) {
    companion object {
        private const val MAX_LIVE_WEBVIEWS = 5
        private const val PRIVATE_PROFILE_NAME = "hop_private"
        private const val MAX_SAVED_STATE_BYTES = 512 * 1024
    }

    val isMultiProfileSupported: Boolean by lazy {
        WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
    }

    private val pool = LinkedHashMap<String, WebView>(MAX_LIVE_WEBVIEWS + 1, 0.75f, true)
    private val tabUrls = HashMap<String, String>()
    private val desktopOverrides = HashMap<String, Boolean>()
    private val forceDarkOverrides = HashMap<String, Boolean>()
    private val mutedTabs = HashSet<String>()
    private val httpBypassHosts = HashSet<String>()

    @Volatile
    var currentSettings: HopSettings = HopSettings()

    @Volatile
    var enabledUserscripts: List<UserscriptEntity> = emptyList()

    @Volatile
    var siteRules: Map<String, SiteRuleEntity> = emptyMap()

    private val stateDir: File by lazy { File(context.cacheDir, "tab_states").apply { mkdirs() } }
    private val thumbDir: File by lazy { File(context.cacheDir, "thumbs").apply { mkdirs() } }
    private val tapToLoadJs: String by lazy {
        runCatching { context.assets.open("tap_to_load_images.js").bufferedReader().readText() }.getOrDefault("")
    }
    private val readabilityJs: String by lazy {
        runCatching { context.assets.open("readability.js").bufferedReader().readText() }.getOrDefault("")
    }

    fun getOrCreateWebView(
        tabId: String,
        initialUrl: String,
        isPrivate: Boolean
    ): WebView? {
        pool[tabId]?.let { existing ->
            applySettingsToWebView(existing, tabId, isPrivate)
            return existing
        }

        evictIfNeeded()

        val webView = runCatching {
            WebView(context).apply {
                isFocusable = true
                isFocusableInTouchMode = true
                setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                    callbacks.onScrollChanged(tabId, scrollY - oldScrollY, scrollY)
                }
                setOnLongClickListener { view ->
                    val wv = view as WebView
                    val hit = wv.hitTestResult
                    val extra = hit.extra
                    if (!extra.isNullOrBlank() && (
                            hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                                hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
                            )
                    ) {
                        callbacks.onLinkLongPressed(tabId, extra, CommandParser.extractHost(extra))
                        true
                    } else {
                        false
                    }
                }
            }
        }.onFailure { err ->
            logDiagnostic("CRASH", "WebViewProvider", "Unable to initialize WebView: ${err.message}")
            callbacks.onTabError(tabId, TabErrorState.WebViewUnavailable)
        }.getOrNull() ?: return null

        if (isPrivate && isMultiProfileSupported) {
            runCatching {
                ProfileStore.getInstance().getOrCreateProfile(PRIVATE_PROFILE_NAME)
                WebViewCompat.setProfile(webView, PRIVATE_PROFILE_NAME)
            }.onFailure { err ->
                logDiagnostic("WARN", "MultiProfile", "Failed assigning private profile: ${err.message}")
            }
        }

        configureWebView(webView, tabId, isPrivate)
        pool[tabId] = webView

        val restored = if (!isPrivate) restoreTabStateFromDisk(tabId, webView) else false
        if (!restored && initialUrl.isNotBlank() && initialUrl != BuiltInData.START_URL) {
            loadUrl(tabId, initialUrl, isPrivate)
        }
        return webView
    }

    fun getExistingWebView(tabId: String): WebView? = pool[tabId]

    fun isTabLive(tabId: String): Boolean = pool.containsKey(tabId)

    fun setTabOverrides(tabId: String, desktop: Boolean, forceDark: Boolean, isPrivate: Boolean) {
        desktopOverrides[tabId] = desktop
        forceDarkOverrides[tabId] = forceDark
        pool[tabId]?.let { applySettingsToWebView(it, tabId, isPrivate) }
    }

    fun setTabMuted(tabId: String, muted: Boolean) {
        if (muted) mutedTabs.add(tabId) else mutedTabs.remove(tabId)
        val wv = pool[tabId] ?: return
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MUTE_AUDIO)) {
            runCatching { WebViewCompat.setAudioMuted(wv, muted) }
        }
    }

    fun allowHttpOnce(host: String) {
        val normalized = host.trim().lowercase().removePrefix("www.")
        if (normalized.isNotBlank()) httpBypassHosts.add(normalized)
    }

    fun applySettingsToAllLive(isPrivateMap: (String) -> Boolean) {
        pool.forEach { (tabId, wv) ->
            applySettingsToWebView(wv, tabId, isPrivateMap(tabId))
        }
    }

    fun loadUrl(tabId: String, rawUrl: String, isPrivate: Boolean) {
        val wv = pool[tabId] ?: return
        callbacks.onTabError(tabId, null)
        val rawHost = CommandParser.extractHost(rawUrl).removePrefix("www.")
        val bypass = httpBypassHosts.contains(rawHost) || SecurityHardening.isLocalOrPrivateHost(rawHost)
        val url = if (currentSettings.httpsFirst && rawUrl.startsWith("http://", ignoreCase = true) && !bypass) {
            SecurityHardening.upgradeToHttps(rawUrl)
        } else {
            rawUrl
        }
        val finalHost = CommandParser.extractHost(url).removePrefix("www.")
        if (currentSettings.strictHttpsOnly && url.startsWith("http://", ignoreCase = true) &&
            !httpBypassHosts.contains(finalHost) && !SecurityHardening.isLocalOrPrivateHost(finalHost)
        ) {
            tabUrls[tabId] = url
            callbacks.onCertUpdated(tabId, null)
            callbacks.onTabError(tabId, TabErrorState.HttpsOnlyWarning(url, finalHost))
            return
        }
        tabUrls[tabId] = url
        applySettingsToWebView(wv, tabId, isPrivate)
        if (currentSettings.globalPrivacyControl) {
            wv.loadUrl(url, mapOf("Sec-GPC" to "1"))
        } else {
            wv.loadUrl(url)
        }
    }

    fun reload(tabId: String) {
        callbacks.onTabError(tabId, null)
        pool[tabId]?.reload()
    }

    fun stopLoading(tabId: String) {
        pool[tabId]?.stopLoading()
    }

    fun goBack(tabId: String): Boolean {
        val wv = pool[tabId] ?: return false
        return if (wv.canGoBack()) {
            callbacks.onTabError(tabId, null)
            wv.goBack()
            true
        } else {
            false
        }
    }

    fun goForward(tabId: String): Boolean {
        val wv = pool[tabId] ?: return false
        return if (wv.canGoForward()) {
            callbacks.onTabError(tabId, null)
            wv.goForward()
            true
        } else {
            false
        }
    }

    fun getBackForwardHistory(tabId: String): List<TabHistoryEntry> {
        val wv = pool[tabId] ?: return emptyList()
        val list = wv.copyBackForwardList()
        val currentIdx = list.currentIndex
        val result = ArrayList<TabHistoryEntry>(list.size)
        for (i in 0 until list.size) {
            val item = list.getItemAtIndex(i)
            result.add(
                TabHistoryEntry(
                    index = i,
                    title = item.title ?: item.url ?: "",
                    url = item.url ?: "",
                    isCurrent = i == currentIdx
                )
            )
        }
        return result.reversed()
    }

    fun goToHistoryIndex(tabId: String, targetIndex: Int) {
        val wv = pool[tabId] ?: return
        val list = wv.copyBackForwardList()
        val steps = targetIndex - list.currentIndex
        if (steps != 0 && wv.canGoBackOrForward(steps)) {
            callbacks.onTabError(tabId, null)
            wv.goBackOrForward(steps)
        }
    }

    fun findInPage(tabId: String, query: String) {
        val wv = pool[tabId] ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            callbacks.onFindResult(tabId, 0, 0)
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(tabId: String, forward: Boolean) {
        pool[tabId]?.findNext(forward)
    }

    fun clearFind(tabId: String) {
        pool[tabId]?.clearMatches()
    }

    fun extractReadableArticle(tabId: String, onResult: (title: String, byline: String, siteName: String, content: String) -> Unit) {
        val wv = pool[tabId]
        if (wv == null || readabilityJs.isBlank()) {
            onResult("", "", "", "")
            return
        }
        wv.evaluateJavascript(readabilityJs) { raw ->
            try {
                val unescaped = if (raw != null && raw.startsWith("\"") && raw.endsWith("\"")) {
                    JSONObject("{\"v\":$raw}").getString("v")
                } else {
                    raw ?: "{}"
                }
                val json = JSONObject(unescaped)
                onResult(
                    json.optString("title"),
                    json.optString("byline"),
                    json.optString("siteName"),
                    json.optString("content")
                )
            } catch (_: Exception) {
                onResult(wv.title.orEmpty(), "", CommandParser.extractHost(wv.url), "")
            }
        }
    }

    fun suspendTab(tabId: String, isPrivate: Boolean) {
        val wv = pool.remove(tabId) ?: return
        if (!isPrivate) {
            saveTabStateToDisk(tabId, wv)
        }
        wv.stopLoading()
        wv.destroy()
    }

    fun destroyTab(tabId: String) {
        pool.remove(tabId)?.let { wv ->
            wv.stopLoading()
            wv.destroy()
        }
        tabUrls.remove(tabId)
        desktopOverrides.remove(tabId)
        forceDarkOverrides.remove(tabId)
        mutedTabs.remove(tabId)
        File(stateDir, "$tabId.state").delete()
        File(thumbDir, "$tabId.jpg").delete()
    }

    fun clearPrivateProfileData() {
        if (isMultiProfileSupported) {
            runCatching {
                val store = ProfileStore.getInstance()
                val profile = store.getProfile(PRIVATE_PROFILE_NAME)
                if (profile != null) {
                    profile.cookieManager.removeAllCookies(null)
                    profile.webStorage.deleteAllData()
                }
            }
        }
    }

    fun clearAllBrowsingWebData(
        clearCookies: Boolean,
        clearCache: Boolean,
        clearSiteStorage: Boolean = clearCookies,
        clearFormData: Boolean = false
    ) {
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        if (clearSiteStorage) {
            android.webkit.WebStorage.getInstance().deleteAllData()
        }
        if (clearCache) {
            pool.values.forEach { it.clearCache(true) }
            runCatching { File(context.cacheDir, "WebView").deleteRecursively() }
        }
        if (clearFormData) {
            pool.values.forEach { it.clearFormData() }
            @Suppress("DEPRECATION")
            runCatching { android.webkit.WebViewDatabase.getInstance(context).clearFormData() }
        }
    }

    fun measureBrowsingDataSizes(): BrowsingDataSizes {
        val dataDir = context.dataDir
        val webViewDir = File(dataDir, "app_webview")
        val cookiesFile = File(webViewDir, "Default/Cookies")
        val cookiesLen = if (cookiesFile.exists()) cookiesFile.length() else 0L
        val storageDir = File(webViewDir, "Default/Local Storage")
        val idbDir = File(webViewDir, "Default/IndexedDB")
        val siteStorageLen = dirSize(storageDir) + dirSize(idbDir)
        val webCacheLen = dirSize(File(context.cacheDir, "WebView")) + dirSize(File(webViewDir, "Default/Cache"))
        val formDb = File(dataDir, "databases/webview.db")
        val formLen = if (formDb.exists()) formDb.length() else 0L
        return BrowsingDataSizes(
            cacheBytes = webCacheLen,
            cookiesBytes = cookiesLen,
            siteStorageBytes = siteStorageLen,
            formDataBytes = formLen
        )
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }

    private fun evictIfNeeded() {
        while (pool.size >= MAX_LIVE_WEBVIEWS) {
            val eldestKey = pool.keys.firstOrNull() ?: break
            val eldestWv = pool.remove(eldestKey) ?: break
            saveTabStateToDisk(eldestKey, eldestWv)
            eldestWv.stopLoading()
            eldestWv.destroy()
        }
    }

    private fun saveTabStateToDisk(tabId: String, webView: WebView) {
        runCatching {
            val bundle = Bundle()
            webView.saveState(bundle)
            val parcel = Parcel.obtain()
            try {
                bundle.writeToParcel(parcel, 0)
                val bytes = parcel.marshall()
                if (bytes.size <= MAX_SAVED_STATE_BYTES * 2) {
                    File(stateDir, "$tabId.state").writeBytes(bytes)
                }
            } finally {
                parcel.recycle()
            }
        }
    }

    private fun restoreTabStateFromDisk(tabId: String, webView: WebView): Boolean {
        val file = File(stateDir, "$tabId.state")
        if (!file.exists()) return false
        return runCatching {
            val bytes = file.readBytes()
            val parcel = Parcel.obtain()
            try {
                parcel.unmarshall(bytes, 0, bytes.size)
                parcel.setDataPosition(0)
                val bundle = Bundle.CREATOR.createFromParcel(parcel)
                webView.restoreState(bundle) != null
            } finally {
                parcel.recycle()
            }
        }.getOrDefault(false)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(webView: WebView, tabId: String, isPrivate: Boolean) {
        applySettingsToWebView(webView, tabId, isPrivate)

        webView.setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
            if (isDoneCounting) {
                callbacks.onFindResult(tabId, activeMatchOrdinal, numberOfMatches)
            }
        }

        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_VIEW_RENDERER_CLIENT_BASIC_USAGE)) {
            WebViewCompat.setWebViewRenderProcessClient(webView, object : WebViewRenderProcessClient() {
                override fun onRenderProcessUnresponsive(view: WebView, renderer: WebViewRenderProcess?) {
                    logDiagnostic("WARN", "Renderer", "Unresponsive renderer on ${view.url}")
                }

                override fun onRenderProcessResponsive(view: WebView, renderer: WebViewRenderProcess?) = Unit
            })
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            val currentPageUrl = webView.url ?: tabUrls[tabId]
            if (url.startsWith("blob:", ignoreCase = true)) {
                handleBlobDownload(webView, url, mimeType ?: "application/octet-stream")
            } else {
                downloadEngine.enqueueHttpDownload(
                    url = url,
                    userAgent = userAgent,
                    contentDisposition = contentDisposition,
                    mimeType = mimeType,
                    contentLength = contentLength,
                    referer = currentPageUrl
                )
                callbacks.onDownloadStarted(android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType))
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url ?: return false
                val scheme = uri.scheme?.lowercase().orEmpty()
                if (scheme == "http" || scheme == "https") {
                    if (scheme == "http" && request.isForMainFrame) {
                        val host = uri.host.orEmpty().lowercase().removePrefix("www.")
                        val bypass = httpBypassHosts.contains(host) || SecurityHardening.isLocalOrPrivateHost(uri.host)
                        if (currentSettings.httpsFirst && !bypass) {
                            val upgraded = uri.buildUpon().scheme("https").build().toString()
                            if (currentSettings.globalPrivacyControl) {
                                view.loadUrl(upgraded, mapOf("Sec-GPC" to "1"))
                            } else {
                                view.loadUrl(upgraded)
                            }
                            return true
                        }
                        if (currentSettings.strictHttpsOnly && !bypass) {
                            callbacks.onTabError(tabId, TabErrorState.HttpsOnlyWarning(uri.toString(), host))
                            return true
                        }
                    }
                    return false
                }
                val sanitized = SecurityHardening.sanitizeExternalIntent(context.packageName, uri)
                val fallback = SecurityHardening.extractSafeFallbackUrl(uri)
                if (sanitized == null) {
                    if (!fallback.isNullOrBlank()) {
                        view.loadUrl(fallback)
                    }
                    return true
                }
                val resolved = context.packageManager.resolveActivity(sanitized, 0)
                if (resolved == null) {
                    if (!fallback.isNullOrBlank()) {
                        view.loadUrl(fallback)
                    }
                    return true
                }
                val targetLabel = runCatching { resolved.loadLabel(context.packageManager).toString() }
                    .getOrDefault(scheme)
                if (currentSettings.externalAppPrompt) {
                    callbacks.onConfirmExternalApp(
                        ExternalAppPrompt(
                            tabId = tabId,
                            intent = sanitized,
                            targetLabel = targetLabel,
                            scheme = scheme,
                            fallbackUrl = fallback
                        )
                    )
                } else {
                    callbacks.onOpenExternalScheme(sanitized)
                }
                return true
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val url = request.url?.toString() ?: return null
                val pageHost = CommandParser.extractHost(tabUrls[tabId] ?: url)

                if (currentSettings.blockWebFonts && isFontRequest(url)) {
                    scope.launch { preferences.recordDataSaved(28_000L) }
                    return emptyResponse()
                }
                if (currentSettings.dataSaverImageMode == DataSaverImageMode.BLOCK && !request.isForMainFrame && isImageRequest(url, request.requestHeaders)) {
                    scope.launch { preferences.recordDataSaved(42_000L) }
                    return emptyResponse()
                }
                if (currentSettings.adBlockEnabled && adBlockEngine.shouldBlock(url, pageHost, request.isForMainFrame)) {
                    val blockedHost = CommandParser.extractHost(url).ifBlank { url.take(40) }
                    callbacks.onTrackerBlocked(tabId, blockedHost, url, 18_432L)
                    scope.launch { preferences.recordBlocked(18_432L) }
                    return emptyResponse()
                }
                return null
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                tabUrls[tabId] = url
                callbacks.onTabError(tabId, null)
                callbacks.onSiteThemeColorDetected(tabId, null)
                callbacks.onCertUpdated(tabId, SecurityHardening.extractSslCertDetails(view.certificate))
                callbacks.onTabMetaChanged(
                    tabId = tabId,
                    url = url,
                    title = view.title ?: url,
                    canGoBack = view.canGoBack(),
                    canGoForward = view.canGoForward(),
                    isLoading = true,
                    progress = 10
                )
                injectSecurityRuntimeScripts(view)
                injectUserscripts(view, url, "document-start")
            }

            override fun onPageFinished(view: WebView, url: String) {
                tabUrls[tabId] = url
                val title = view.title?.takeIf { it.isNotBlank() } ?: url
                callbacks.onCertUpdated(tabId, SecurityHardening.extractSslCertDetails(view.certificate))
                callbacks.onTabMetaChanged(
                    tabId = tabId,
                    url = url,
                    title = title,
                    canGoBack = view.canGoBack(),
                    canGoForward = view.canGoForward(),
                    isLoading = false,
                    progress = 100
                )
                if (url.startsWith("http")) {
                    callbacks.onPageLoadRecorded(tabId, url)
                }
                if (!isPrivate && url.startsWith("http")) {
                    callbacks.onVisitRecorded(tabId, title, url)
                    captureThumbnail(tabId, view)
                }
                if (currentSettings.adBlockEnabled && url.startsWith("http")) {
                    injectCosmeticCss(view, CommandParser.extractHost(url))
                }
                injectSecurityRuntimeScripts(view)
                injectBlobDownloadHook(view)
                if (currentSettings.dataSaverImageMode == DataSaverImageMode.TAP_TO_LOAD && tapToLoadJs.isNotBlank()) {
                    view.evaluateJavascript(tapToLoadJs, null)
                }
                extractSiteThemeColor(view, tabId)
                injectUserscripts(view, url, "document-end")
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (!request.isForMainFrame) return
                val code = error.errorCode
                val desc = error.description?.toString().orEmpty()
                val failingUrl = request.url?.toString().orEmpty()
                val kind = when (code) {
                    ERROR_HOST_LOOKUP -> TabErrorState.NetworkError.Kind.DNS
                    ERROR_TIMEOUT -> TabErrorState.NetworkError.Kind.TIMEOUT
                    ERROR_CONNECT -> TabErrorState.NetworkError.Kind.CONNECTION
                    else -> {
                        if (desc.contains("INTERNET_DISCONNECTED", true) || desc.contains("OFFLINE", true)) {
                            TabErrorState.NetworkError.Kind.OFFLINE
                        } else {
                            TabErrorState.NetworkError.Kind.OTHER
                        }
                    }
                }
                logDiagnostic("ERROR", "WebView", "Load error ($code) on $failingUrl: $desc")
                callbacks.onTabError(
                    tabId,
                    TabErrorState.NetworkError(code, desc, failingUrl, kind)
                )
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
                val url = error.url ?: view.url.orEmpty()
                val host = CommandParser.extractHost(url)
                val reason = when (error.primaryError) {
                    SslError.SSL_EXPIRED -> "Certificate expired"
                    SslError.SSL_IDMISMATCH -> "Hostname mismatch"
                    SslError.SSL_NOTYETVALID -> "Certificate not yet valid"
                    SslError.SSL_UNTRUSTED -> "Untrusted certificate authority"
                    SslError.SSL_DATE_INVALID -> "Certificate date invalid"
                    else -> "Invalid TLS certificate"
                }
                logDiagnostic("SSL", "TLS", "Blocked SSL error on $host: $reason")
                callbacks.onTabError(tabId, TabErrorState.SslWarning(url, host, reason))
            }

            override fun onSafeBrowsingHit(
                view: WebView,
                request: WebResourceRequest,
                threatType: Int,
                callback: SafeBrowsingResponse
            ) {
                logDiagnostic("WARN", "SafeBrowsing", "Threat $threatType on ${request.url}")
                callback.backToSafety(true)
            }

            override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                val url = view.url ?: tabUrls[tabId].orEmpty()
                logDiagnostic(
                    "CRASH",
                    "Renderer",
                    "WebView render process gone (didCrash=${detail.didCrash()}) on $url"
                )
                pool.remove(tabId)
                runCatching { view.destroy() }
                callbacks.onTabError(tabId, TabErrorState.RendererCrash(url))
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                callbacks.onTabMetaChanged(
                    tabId = tabId,
                    url = view.url ?: tabUrls[tabId].orEmpty(),
                    title = view.title ?: "",
                    canGoBack = view.canGoBack(),
                    canGoForward = view.canGoForward(),
                    isLoading = newProgress < 100,
                    progress = newProgress
                )
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!title.isNullOrBlank()) {
                    callbacks.onTabMetaChanged(
                        tabId = tabId,
                        url = view.url ?: tabUrls[tabId].orEmpty(),
                        title = title,
                        canGoBack = view.canGoBack(),
                        canGoForward = view.canGoForward(),
                        isLoading = view.progress < 100,
                        progress = view.progress
                    )
                }
            }

            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val hit = view.hitTestResult
                val targetUrl = hit.extra
                if (SecurityHardening.isIncomingUriSafe(targetUrl)) {
                    callbacks.onOpenNewTab(targetUrl!!, isPrivate)
                    return true
                }
                val transport = resultMsg?.obj as? WebView.WebViewTransport
                if (transport != null) {
                    val tempWebView = runCatching { WebView(context) }.getOrNull() ?: return false
                    var resolvedHandled = false
                    val timeoutJob = scope.launch(Dispatchers.Main) {
                        delay(8_000L)
                        if (!resolvedHandled) {
                            resolvedHandled = true
                            runCatching { tempWebView.destroy() }
                        }
                    }
                    tempWebView.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(v: WebView, req: WebResourceRequest): Boolean {
                            val resolved = req.url?.toString()
                            if (!resolvedHandled) {
                                resolvedHandled = true
                                timeoutJob.cancel()
                                if (SecurityHardening.isIncomingUriSafe(resolved)) {
                                    callbacks.onOpenNewTab(resolved!!, isPrivate)
                                }
                                runCatching { tempWebView.destroy() }
                            }
                            return true
                        }
                    }
                    transport.webView = tempWebView
                    resultMsg.sendToTarget()
                    return true
                }
                return false
            }

            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                callbacks.onShowFileChooser(filePathCallback, fileChooserParams)
                return true
            }

            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                callbacks.onEnterFullscreen(view, callback)
            }

            override fun onHideCustomView() {
                callbacks.onExitFullscreen()
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                if (currentSettings.routeMode == RouteMode.TOR) {
                    request.deny()
                    return
                }
                val origin = request.origin?.toString().orEmpty()
                val res = request.resources ?: emptyArray()
                val permType = when {
                    res.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE) -> "CAMERA"
                    res.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE) -> "MICROPHONE"
                    res.contains(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID) -> "PROTECTED_MEDIA"
                    else -> {
                        request.deny()
                        return
                    }
                }
                val label = when (permType) {
                    "CAMERA" -> "camera"
                    "MICROPHONE" -> "microphone"
                    else -> "protected media"
                }
                callbacks.onRequestSitePermission(
                    SitePermissionPrompt(
                        origin = origin,
                        permissionType = permType,
                        label = label,
                        onDecision = { allow, _ ->
                            if (allow) request.grant(res) else request.deny()
                        }
                    )
                )
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String,
                callback: GeolocationPermissions.Callback
            ) {
                if (currentSettings.routeMode == RouteMode.TOR) {
                    callback.invoke(origin, false, false)
                    return
                }
                callbacks.onRequestSitePermission(
                    SitePermissionPrompt(
                        origin = origin,
                        permissionType = "LOCATION",
                        label = "location",
                        onDecision = { allow, remember ->
                            callback.invoke(origin, allow, remember)
                        }
                    )
                )
            }
        }
    }

    private fun extractSiteThemeColor(webView: WebView, tabId: String) {
        if (!currentSettings.siteThemeColorTint) {
            callbacks.onSiteThemeColorDetected(tabId, null)
            return
        }
        val js = "(function(){var m=document.querySelector('meta[name=\"theme-color\"]');return m?m.getAttribute('content'):'';})();"
        webView.evaluateJavascript(js) { raw ->
            val cleaned = raw?.trim()?.trim('"')?.trim().orEmpty()
            val hex = if (parseHexColorOrNull(cleaned) != null) cleaned else null
            callbacks.onSiteThemeColorDetected(tabId, hex)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun applySettingsToWebView(webView: WebView, tabId: String, isPrivate: Boolean) {
        val settings = webView.settings
        val s = currentSettings
        val host = CommandParser.extractHost(tabUrls[tabId] ?: webView.url)
        val siteRule = if (host.isNotBlank()) siteRules[host] else null

        val useDesktop = desktopOverrides[tabId] ?: siteRule?.desktopMode ?: false
        val useForceDark = forceDarkOverrides[tabId] ?: siteRule?.forceDark ?: false

        settings.javaScriptEnabled = s.javaScriptEnabled
        settings.domStorageEnabled = true
        settings.databaseEnabled = !isPrivate
        settings.loadsImagesAutomatically = s.dataSaverImageMode != DataSaverImageMode.BLOCK
        settings.blockNetworkImage = s.dataSaverImageMode == DataSaverImageMode.BLOCK
        settings.mediaPlaybackRequiresUserGesture = s.blockAutoplay
        settings.textZoom = s.textZoom
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.setSupportMultipleWindows(true)
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.mixedContentMode = if (s.blockMixedContent) {
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        } else {
            WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        @Suppress("DEPRECATION")
        settings.saveFormData = false

        settings.allowFileAccess = false
        settings.allowContentAccess = false
        @Suppress("DEPRECATION")
        settings.allowFileAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        settings.allowUniversalAccessFromFileURLs = false

        if (useDesktop) {
            settings.userAgentString =
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36"
        } else {
            settings.userAgentString = null
        }

        val cm = if (isPrivate && isMultiProfileSupported) {
            runCatching { ProfileStore.getInstance().getProfile(PRIVATE_PROFILE_NAME)?.cookieManager }.getOrNull()
                ?: CookieManager.getInstance()
        } else {
            CookieManager.getInstance()
        }
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(webView, !s.blockThirdPartyCookies)

        if (WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)) {
            WebSettingsCompat.setSafeBrowsingEnabled(settings, s.safeBrowsingEnabled)
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.BACK_FORWARD_CACHE)) {
            WebSettingsCompat.setBackForwardCacheEnabled(settings, s.backForwardCache)
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_AUTHENTICATION)) {
            WebSettingsCompat.setWebAuthenticationSupport(
                settings,
                if (s.webAuthnEnabled) {
                    WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_FOR_APP
                } else {
                    WebSettingsCompat.WEB_AUTHENTICATION_SUPPORT_NONE
                }
            )
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
            WebSettingsCompat.setRequestedWithHeaderOriginAllowList(
                settings,
                if (s.stripRequestedWith) emptySet() else setOf("*")
            )
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MUTE_AUDIO)) {
            runCatching { WebViewCompat.setAudioMuted(webView, mutedTabs.contains(tabId)) }
        }

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, useForceDark)
        } else if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            @Suppress("DEPRECATION")
            WebSettingsCompat.setForceDark(
                settings,
                if (useForceDark) WebSettingsCompat.FORCE_DARK_ON else WebSettingsCompat.FORCE_DARK_OFF
            )
        }
    }

    private fun injectCosmeticCss(webView: WebView, host: String) {
        if (!currentSettings.javaScriptEnabled || host.isBlank()) return
        val css = adBlockEngine.getCosmeticCssForHost(host)
        if (css.isBlank()) return
        val quotedCss = JSONObject.quote(css)
        val js = """
            (function(){
              try {
                var id='__hop_cosmetic';
                var el=document.getElementById(id);
                if(!el){
                  el=document.createElement('style');
                  el.id=id;
                  (document.head||document.documentElement).appendChild(el);
                }
                el.textContent=$quotedCss;
              } catch(e){}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun injectSecurityRuntimeScripts(webView: WebView) {
        if (!currentSettings.javaScriptEnabled) return
        val s = currentSettings
        val blockRtc = s.routeMode == RouteMode.TOR || s.blockWebRtcLeaks
        if (s.globalPrivacyControl || s.antiFingerprint || blockRtc) {
            val js = SecurityHardening.antiFingerprintScript(
                enableGpc = s.globalPrivacyControl,
                enableAntiFingerprint = s.antiFingerprint,
                blockWebRtcLeaks = blockRtc
            )
            webView.evaluateJavascript(js, null)
        }
        if (s.routeMode == RouteMode.TOR) {
            injectTorMediaDeviceGuard(webView)
        }
    }

    private fun injectTorMediaDeviceGuard(webView: WebView) {
        if (!currentSettings.javaScriptEnabled) return
        val js = """
            (function(){
              try {
                if ('RTCDataChannel' in window) window.RTCDataChannel = function(){ throw new DOMException('Disabled in Tor route', 'NotAllowedError'); };
                if (navigator.mediaDevices) {
                  navigator.mediaDevices.getUserMedia = function(){ return Promise.reject(new DOMException('Disabled in Tor route', 'NotAllowedError')); };
                  navigator.mediaDevices.enumerateDevices = function(){ return Promise.resolve([]); };
                }
              } catch(e){}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun injectBlobDownloadHook(webView: WebView) {
        if (!currentSettings.javaScriptEnabled) return
        val js = """
            (function(){
              if(window.__hopBlobHook) return;
              window.__hopBlobHook = true;
              document.addEventListener('click', function(ev){
                var t = ev.target;
                while(t && t.tagName !== 'A') t = t.parentElement;
                if(t && t.href && t.href.indexOf('blob:') === 0 && t.download){
                  window.__hopLastDownloadName = t.download;
                }
              }, true);
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun injectUserscripts(webView: WebView, url: String, runAt: String) {
        if (!currentSettings.javaScriptEnabled) return
        val matched = UserscriptMatcher.matchingScriptsFor(enabledUserscripts, url, runAt)
        matched.forEach { script ->
            val wrapped = "(function(){try{\n${script.code}\n}catch(e){}})();"
            webView.evaluateJavascript(wrapped, null)
        }
    }

    private suspend fun evaluateJsAsync(webView: WebView, script: String): String =
        suspendCancellableCoroutine { cont ->
            webView.evaluateJavascript(script) { raw ->
                if (cont.isActive) cont.resume(raw.orEmpty())
            }
        }

    private fun handleBlobDownload(webView: WebView, blobUrl: String, mimeType: String) {
        val token = "__hopBlob_${System.nanoTime()}"
        val safeUrl = JSONObject.quote(blobUrl)
        val js = """
            (function(){
              window['$token'] = { status: 'pending' };
              var nameHint = window.__hopLastDownloadName || '';
              fetch($safeUrl).then(function(r){ return r.blob(); }).then(function(b){
                var reader = new FileReader();
                reader.onloadend = function(){
                  window['$token'] = { status: 'done', data: reader.result, type: b.type || '', name: nameHint };
                };
                reader.readAsDataURL(b);
              }).catch(function(e){
                window['$token'] = { status: 'error', msg: String(e) };
              });
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)

        scope.launch(Dispatchers.Main) {
            repeat(50) {
                delay(150)
                val raw = evaluateJsAsync(
                    webView,
                    "(function(){var r=window['$token']; if(r && r.status!=='pending'){ delete window['$token']; return JSON.stringify(r); } return '';})()"
                )
                val cleaned = if (raw.startsWith("\"") && raw.endsWith("\"")) {
                    runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
                } else raw
                if (cleaned.isNotBlank()) {
                    runCatching {
                        val obj = JSONObject(cleaned)
                        if (obj.optString("status") == "done") {
                            val data = obj.optString("data")
                            val resolvedMime = obj.optString("type").ifBlank { mimeType }
                            val nameHint = obj.optString("name")
                            downloadEngine.saveBlobBase64(data, nameHint, resolvedMime)
                            callbacks.onDownloadStarted(nameHint.ifBlank { "blob download" })
                        }
                    }
                    return@launch
                }
            }
        }
    }

    private fun captureThumbnail(tabId: String, webView: WebView) {
        if (webView.width <= 0 || webView.height <= 0) return
        runCatching {
            val targetW = 240
            val targetH = ((webView.height.toFloat() / webView.width.toFloat()) * targetW).toInt().coerceIn(180, 420)
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            val scale = targetW.toFloat() / webView.width.toFloat()
            canvas.scale(scale, scale)
            webView.draw(canvas)
            scope.launch(Dispatchers.IO) {
                val outFile = File(thumbDir, "$tabId.jpg")
                FileOutputStream(outFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 70, fos)
                }
                bmp.recycle()
                callbacks.onThumbnailUpdated(tabId, outFile.absolutePath)
            }
        }
    }

    private fun emptyResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    private fun isFontRequest(url: String): Boolean {
        val path = url.substringBefore("?").lowercase()
        return path.endsWith(".woff2") || path.endsWith(".woff") || path.endsWith(".ttf") ||
            path.endsWith(".otf") || path.endsWith(".eot")
    }

    private fun isImageRequest(url: String, headers: Map<String, String>): Boolean {
        val accept = headers["Accept"] ?: headers["accept"] ?: ""
        if (accept.startsWith("image/", ignoreCase = true)) return true
        val path = url.substringBefore("?").lowercase()
        return path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") ||
            path.endsWith(".gif") || path.endsWith(".webp") || path.endsWith(".avif")
    }

    private fun logDiagnostic(level: String, source: String, message: String) {
        scope.launch(Dispatchers.IO) {
            diagnosticLogDao.insert(DiagnosticLogEntity(level = level, source = source, message = message))
            diagnosticLogDao.trimOld()
        }
    }
}
