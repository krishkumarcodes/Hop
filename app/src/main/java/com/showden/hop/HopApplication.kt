package com.showden.hop

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.showden.hop.data.db.DiagnosticLogEntity
import com.showden.hop.data.db.HopDatabase
import com.showden.hop.data.prefs.HopPreferences
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.SearchSuggestionClient
import com.showden.hop.downloads.DownloadManagerEngine
import com.showden.hop.downloads.DownloadService
import com.showden.hop.privacy.AdBlockEngine
import com.showden.hop.route.RouteManager
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class HopApplication : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: HopDatabase
        private set
    lateinit var preferences: HopPreferences
        private set
    lateinit var httpClient: OkHttpClient
        private set
    lateinit var adBlockEngine: AdBlockEngine
        private set
    lateinit var downloadEngine: DownloadManagerEngine
        private set
    lateinit var suggestionClient: SearchSuggestionClient
        private set
    lateinit var routeManager: RouteManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = HopDatabase.getInstance(this)
        preferences = HopPreferences(this)
        httpClient = OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.RESTRICTED_TLS, ConnectionSpec.MODERN_TLS))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        adBlockEngine = AdBlockEngine(this, httpClient)
        downloadEngine = DownloadManagerEngine(
            context = this,
            httpClient = httpClient,
            downloadDao = database.downloadDao(),
            diagnosticLogDao = database.diagnosticLogDao()
        )
        suggestionClient = SearchSuggestionClient(httpClient)
        routeManager = RouteManager(this, database.diagnosticLogDao())

        DownloadService.ensureChannel(this)

        // Heavy initialization strictly off the main thread for <1s cold start
        appScope.launch {
            runCatching {
                if (WebViewFeature.isFeatureSupported(WebViewFeature.START_SAFE_BROWSING)) {
                    WebViewCompat.startSafeBrowsing(this@HopApplication) { }
                }
            }
            seedInitialData()
            adBlockEngine.updateAllowlistedHosts(database.siteRuleDao().getAllowlistedHosts())
            adBlockEngine.loadFiltersOffMainThread()
            val settings = preferences.settingsFlow.first()
            if (settings.routeMode != RouteMode.DIRECT) {
                routeManager.applyRoute(
                    mode = settings.routeMode,
                    dnsPreset = settings.dnsPreset,
                    bridgeMode = settings.torBridgeMode,
                    customBridgeLine = settings.torCustomBridgeLine
                )
            }
            maybeWeeklyFilterUpdate()
        }

        // Record uncaught exceptions locally on-device for Diagnostics screen
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                kotlinx.coroutines.runBlocking(Dispatchers.IO) {
                    database.diagnosticLogDao().insert(
                        DiagnosticLogEntity(
                            level = "CRASH",
                            source = thread.name,
                            message = "${throwable::class.java.simpleName}: ${throwable.message}\n${throwable.stackTraceToString().take(800)}"
                        )
                    )
                }
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    private suspend fun seedInitialData() {
        database.searchEngineDao().insertIgnore(BuiltInData.defaultSearchEngines)
        if (database.speedDialDao().getAll().isEmpty()) {
            BuiltInData.defaultSpeedDials.forEach { database.speedDialDao().insert(it) }
        }
    }

    private fun isOnUnmeteredWifi(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private suspend fun maybeWeeklyFilterUpdate() {
        val settings = preferences.settingsFlow.first()
        if (!settings.weeklyFilterUpdate) return
        if (!isOnUnmeteredWifi()) return
        val weekMs = 7L * 24L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        if (now - settings.lastFilterUpdateMs > weekMs) {
            val res = adBlockEngine.updateRemoteLists()
            if (res.isSuccess) {
                preferences.setLastFilterUpdateMs(now)
            }
        }
    }
}
