package com.showden.hop.ui

import android.app.Application
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.showden.hop.HopApplication
import com.showden.hop.browser.BlockedRequestEntry
import com.showden.hop.browser.BrowsingDataSizes
import com.showden.hop.browser.ExternalAppPrompt
import com.showden.hop.browser.SecurityHardening
import com.showden.hop.browser.SitePermissionPrompt
import com.showden.hop.browser.SslCertDetails
import com.showden.hop.browser.TabHistoryEntry
import com.showden.hop.browser.WebViewCallbacks
import com.showden.hop.browser.WebViewPool
import com.showden.hop.data.backup.BackupExporter
import com.showden.hop.data.db.BlockedDomainEntity
import com.showden.hop.data.db.BookmarkEntity
import com.showden.hop.data.db.CustomThemeEntity
import com.showden.hop.data.db.DailyStatEntity
import com.showden.hop.data.db.DiagnosticLogEntity
import com.showden.hop.data.db.DownloadEntity
import com.showden.hop.data.db.HistoryEntity
import com.showden.hop.data.db.ReadingListEntity
import com.showden.hop.data.db.SearchEngineEntity
import com.showden.hop.data.db.SitePermissionEntity
import com.showden.hop.data.db.SiteRuleEntity
import com.showden.hop.data.db.SpeedDialEntity
import com.showden.hop.data.db.TabEntity
import com.showden.hop.data.db.UserscriptEntity
import com.showden.hop.data.prefs.DataSaverImageMode
import com.showden.hop.data.prefs.DnsPreset
import com.showden.hop.data.prefs.GestureAction
import com.showden.hop.data.prefs.HopSettings
import com.showden.hop.data.prefs.ReaderFont
import com.showden.hop.data.prefs.ReaderThemeMode
import com.showden.hop.data.prefs.ReaderWidthMode
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.data.prefs.TabViewMode
import com.showden.hop.data.prefs.TorBridgeMode
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.domain.commands.HopAction
import com.showden.hop.privacy.FilterStats
import com.showden.hop.route.RouteState
import com.showden.hop.route.RouteStatus
import com.showden.hop.ui.components.LinkPeekTarget
import com.showden.hop.ui.components.QuickActionId
import com.showden.hop.ui.components.TickerMessage
import com.showden.hop.ui.components.TickerTone
import com.showden.hop.ui.components.WallpaperProcessor
import com.showden.hop.ui.theme.HopThemeId
import com.showden.hop.ui.theme.extractWallpaperSeedHex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

typealias ClosedTabEntry = BrowserTab
typealias TabHistoryNode = TabHistoryEntry
typealias PendingPermissionPrompt = SitePermissionPrompt

data class TabErrorState(
    val isSslError: Boolean,
    val description: String,
    val failingUrl: String,
    val isHttpsOnlyWarning: Boolean = false,
    val isWebViewUnavailable: Boolean = false
)

enum class SuggestionKind {
    OPEN_TAB,
    BOOKMARK,
    HISTORY,
    COMMAND,
    BANG,
    SEARCH,
    DIRECT_URL
}

data class CommandSuggestion(
    val kind: SuggestionKind,
    val title: String,
    val subtitle: String = "",
    val insertText: String,
    val tabId: String? = null
)

data class BrowserTab(
    val id: String,
    val url: String = BuiltInData.START_URL,
    val title: String = "start",
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false,
    val groupName: String = "",
    val sortOrder: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val desktopMode: Boolean = false,
    val forceDark: Boolean = false,
    val blockedCount: Int = 0,
    val isMuted: Boolean = false,
    val certDetails: SslCertDetails? = null,
    val errorState: TabErrorState? = null,
    val thumbnailPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastActiveAt: Long = System.currentTimeMillis()
)

sealed interface BrowserPanel {
    data object None : BrowserPanel
    data object Menu : BrowserPanel
    data object Tabs : BrowserPanel
    data object ThemeStudio : BrowserPanel
    data object Stats : BrowserPanel
    data object QuickActions : BrowserPanel
    data object Bookmarks : BrowserPanel
    data object History : BrowserPanel
    data object ReadingList : BrowserPanel
    data object Downloads : BrowserPanel
    data object Settings : BrowserPanel
    data object Userscripts : BrowserPanel
    data object QrShow : BrowserPanel
    data object QrScan : BrowserPanel
    data object Diagnostics : BrowserPanel
    data object Licenses : BrowserPanel
    data object Help : BrowserPanel
    data object Reader : BrowserPanel
    data object TabHistory : BrowserPanel
    data object ClearData : BrowserPanel
    data object SiteShield : BrowserPanel
}

data class ReaderArticle(
    val title: String,
    val byline: String,
    val siteName: String,
    val url: String,
    val content: String,
    val savedOfflineId: Long? = null
)

sealed interface UiEvent {
    data class ShareUrl(val url: String, val title: String) : UiEvent
    data class PrintPdf(val webView: WebView, val title: String) : UiEvent
    data class LaunchFileChooser(
        val callback: ValueCallback<Array<Uri>>,
        val params: WebChromeClient.FileChooserParams
    ) : UiEvent
    data class OpenExternalIntent(val intent: Intent) : UiEvent
    data class CopyText(val text: String) : UiEvent
}

class HopViewModel(application: Application) : AndroidViewModel(application), WebViewCallbacks {

    private val app = application as HopApplication
    private val db = app.database
    val preferences = app.preferences
    val adBlockEngine = app.adBlockEngine
    val downloadEngine = app.downloadEngine
    val routeManager = app.routeManager

    private val tickerSeq = AtomicLong(1L)

    private val todayKey: String
        get() = LocalDate.now().toString()

    val webViewPool = WebViewPool(
        context = application,
        scope = viewModelScope,
        adBlockEngine = adBlockEngine,
        downloadEngine = downloadEngine,
        preferences = preferences,
        diagnosticLogDao = db.diagnosticLogDao(),
        callbacks = this
    )

    val settings: StateFlow<HopSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, HopSettings())

    val routeState: StateFlow<RouteState> = routeManager.state

    val bookmarks: StateFlow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = db.historyDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val readingList: StateFlow<List<ReadingListEntity>> = db.readingListDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speedDials: StateFlow<List<SpeedDialEntity>> = db.speedDialDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = db.downloadDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchEngines: StateFlow<List<SearchEngineEntity>> = db.searchEngineDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuiltInData.defaultSearchEngines)

    val userscripts: StateFlow<List<UserscriptEntity>> = db.userscriptDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sitePermissions: StateFlow<List<SitePermissionEntity>> = db.sitePermissionDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val siteRules: StateFlow<List<SiteRuleEntity>> = db.siteRuleDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diagnosticLogs: StateFlow<List<DiagnosticLogEntity>> = db.diagnosticLogDao().observeLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customThemes: StateFlow<List<CustomThemeEntity>> = db.customThemeDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayStat: StateFlow<DailyStatEntity> = db.dailyStatDao().observeDay(todayKey)
        .combine(MutableStateFlow(Unit)) { entity, _ -> entity ?: DailyStatEntity(dateKey = todayKey) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DailyStatEntity(dateKey = todayKey))

    val recentDailyStats: StateFlow<List<DailyStatEntity>> = db.dailyStatDao().observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topBlockedDomains: StateFlow<List<BlockedDomainEntity>> = db.blockedDomainDao().observeTop(25)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _tabs = MutableStateFlow<List<BrowserTab>>(emptyList())
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow<String?>(null)
    val activeTabId: StateFlow<String?> = _activeTabId.asStateFlow()

    val activeTab: StateFlow<BrowserTab?> = combine(_tabs, _activeTabId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _lastTabSwitchDirection = MutableStateFlow(0)
    val lastTabSwitchDirection: StateFlow<Int> = _lastTabSwitchDirection.asStateFlow()

    // Split View state
    private val _splitTabId = MutableStateFlow<String?>(null)
    val splitTabId: StateFlow<String?> = _splitTabId.asStateFlow()

    val splitTab: StateFlow<BrowserTab?> = combine(_tabs, _splitTabId) { list, id ->
        if (id == null) null else list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _splitRatio = MutableStateFlow(0.5f)
    val splitRatio: StateFlow<Float> = _splitRatio.asStateFlow()

    private val _focusedSplitPane = MutableStateFlow(0)
    val focusedSplitPane: StateFlow<Int> = _focusedSplitPane.asStateFlow()

    private val _recentlyClosedTabs = MutableStateFlow<List<ClosedTabEntry>>(emptyList())
    val recentlyClosedTabs: StateFlow<List<ClosedTabEntry>> = _recentlyClosedTabs.asStateFlow()

    private val _activePanel = MutableStateFlow<BrowserPanel>(BrowserPanel.None)
    val activePanel: StateFlow<BrowserPanel> = _activePanel.asStateFlow()

    private val _settingsInitialCategory = MutableStateFlow<String?>(null)
    val settingsInitialCategory: StateFlow<String?> = _settingsInitialCategory.asStateFlow()

    private val _isCommandFocused = MutableStateFlow(false)
    val isCommandFocused: StateFlow<Boolean> = _isCommandFocused.asStateFlow()

    private val _commandInput = MutableStateFlow("")
    val commandInput: StateFlow<String> = _commandInput.asStateFlow()

    private val _suggestions = MutableStateFlow<List<CommandSuggestion>>(emptyList())
    val suggestions: StateFlow<List<CommandSuggestion>> = _suggestions.asStateFlow()

    private val _toolbarVisible = MutableStateFlow(true)
    val toolbarVisible: StateFlow<Boolean> = _toolbarVisible.asStateFlow()

    private val _findBarVisible = MutableStateFlow(false)
    val findBarVisible: StateFlow<Boolean> = _findBarVisible.asStateFlow()

    private val _findQuery = MutableStateFlow("")
    val findQuery: StateFlow<String> = _findQuery.asStateFlow()

    private val _findMatchState = MutableStateFlow(0 to 0)
    val findMatchState: StateFlow<Pair<Int, Int>> = _findMatchState.asStateFlow()

    private val _readerArticle = MutableStateFlow<ReaderArticle?>(null)
    val readerArticle: StateFlow<ReaderArticle?> = _readerArticle.asStateFlow()

    private val _tabHistoryEntries = MutableStateFlow<List<TabHistoryNode>>(emptyList())
    val tabHistoryEntries: StateFlow<List<TabHistoryNode>> = _tabHistoryEntries.asStateFlow()

    private val _pendingPermissionPrompt = MutableStateFlow<PendingPermissionPrompt?>(null)
    val pendingPermissionPrompt: StateFlow<PendingPermissionPrompt?> = _pendingPermissionPrompt.asStateFlow()

    private val _pendingExternalAppPrompt = MutableStateFlow<ExternalAppPrompt?>(null)
    val pendingExternalAppPrompt: StateFlow<ExternalAppPrompt?> = _pendingExternalAppPrompt.asStateFlow()

    private val _linkPeekTarget = MutableStateFlow<LinkPeekTarget?>(null)
    val linkPeekTarget: StateFlow<LinkPeekTarget?> = _linkPeekTarget.asStateFlow()

    private val _fullscreenView = MutableStateFlow<Pair<View, WebChromeClient.CustomViewCallback>?>(null)
    val fullscreenView: StateFlow<Pair<View, WebChromeClient.CustomViewCallback>?> = _fullscreenView.asStateFlow()

    private val _filterStats = MutableStateFlow(FilterStats())
    val filterStats: StateFlow<FilterStats> = _filterStats.asStateFlow()

    private val _isUpdatingFilters = MutableStateFlow(false)
    val isUpdatingFilters: StateFlow<Boolean> = _isUpdatingFilters.asStateFlow()

    private val _perTabBlockedRequests = MutableStateFlow<Map<String, List<BlockedRequestEntry>>>(emptyMap())
    val perTabBlockedRequests: StateFlow<Map<String, List<BlockedRequestEntry>>> = _perTabBlockedRequests.asStateFlow()

    private val _dataSizes = MutableStateFlow(BrowsingDataSizes())
    val dataSizes: StateFlow<BrowsingDataSizes> = _dataSizes.asStateFlow()

    private val _isUnlocked = MutableStateFlow(true)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _showTutorialReplay = MutableStateFlow(false)
    val showTutorialReplay: StateFlow<Boolean> = _showTutorialReplay.asStateFlow()

    private val _siteThemeColors = MutableStateFlow<Map<String, String>>(emptyMap())
    val activeSiteThemeColorHex: StateFlow<String?> = combine(activeTab, _siteThemeColors, settings) { tab, map, s ->
        if (!s.siteThemeColorTint || tab == null) null else map[tab.id]
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _tickerQueue = MutableStateFlow<List<TickerMessage>>(emptyList())
    val currentTicker: StateFlow<TickerMessage?> = _tickerQueue
        .combine(MutableStateFlow(Unit)) { q, _ -> q.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Shared TTS Read-Aloud Controller
    private var ttsEngine: TextToSpeech? = null
    private var ttsReady = false
    private val _ttsActive = MutableStateFlow(false)
    val ttsActive: StateFlow<Boolean> = _ttsActive.asStateFlow()
    private val _ttsPaused = MutableStateFlow(false)
    val ttsPaused: StateFlow<Boolean> = _ttsPaused.asStateFlow()
    private val _ttsRate = MutableStateFlow(1.0f)
    val ttsRate: StateFlow<Float> = _ttsRate.asStateFlow()
    private val _ttsTitle = MutableStateFlow("")
    val ttsTitle: StateFlow<String> = _ttsTitle.asStateFlow()
    private var ttsTextCache: String = ""

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private var suggestionJob: Job? = null
    private var isForegrounded = false
    private val lastObservedDownloadPct = HashMap<String, Int>()

    init {
        viewModelScope.launch {
            settings.collect { s ->
                webViewPool.currentSettings = s
                webViewPool.applySettingsToAllLive { tabId ->
                    _tabs.value.firstOrNull { it.id == tabId }?.isPrivate ?: false
                }
            }
        }
        viewModelScope.launch {
            userscripts.collect { list ->
                webViewPool.enabledUserscripts = list.filter { it.enabled }
            }
        }
        viewModelScope.launch {
            siteRules.collect { rules ->
                val map = rules.associateBy { it.host }
                webViewPool.siteRules = map
                adBlockEngine.updateAllowlistedHosts(rules.filter { it.adBlockAllowlisted }.map { it.host })
            }
        }
        viewModelScope.launch {
            downloads.collect { list ->
                list.forEach { d ->
                    val prevStatus = lastObservedDownloadPct[d.id]
                    if (d.status == "COMPLETED" && prevStatus != 100) {
                        lastObservedDownloadPct[d.id] = 100
                        showTicker(
                            tone = TickerTone.SUCCESS,
                            text = "downloaded -> ${d.fileName}",
                            actionLabel = "open",
                            onAction = { openPanel(BrowserPanel.Downloads) }
                        )
                    } else if (d.status == "FAILED" && prevStatus != -99) {
                        lastObservedDownloadPct[d.id] = -99
                        showTicker(
                            tone = TickerTone.ERROR,
                            text = "download failed: ${d.fileName}",
                            actionLabel = "view",
                            onAction = { openPanel(BrowserPanel.Downloads) }
                        )
                    } else if (d.status == "RUNNING") {
                        val pct = if (d.totalBytes > 0) ((d.bytesDownloaded * 100) / d.totalBytes).toInt() else 0
                        lastObservedDownloadPct[d.id] = pct
                    }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            var pendingSeconds = 0L
            while (isActive) {
                delay(1000L)
                if (isForegrounded && _isUnlocked.value) {
                    pendingSeconds++
                    if (pendingSeconds >= 5L) {
                        val toAdd = pendingSeconds
                        pendingSeconds = 0L
                        updateDailyStat { it.copy(activeSeconds = it.activeSeconds + toAdd) }
                    }
                } else if (pendingSeconds > 0L) {
                    val toAdd = pendingSeconds
                    pendingSeconds = 0L
                    updateDailyStat { it.copy(activeSeconds = it.activeSeconds + toAdd) }
                }
            }
        }
        viewModelScope.launch {
            val s = preferences.settingsFlow.first()
            if (s.biometricLockEnabled) {
                _isUnlocked.value = false
            }
            restoreSavedSession()
            delay(600)
            _filterStats.value = adBlockEngine.getStats()
        }
    }

    fun setAppForeground(foreground: Boolean) {
        isForegrounded = foreground
    }

    private suspend fun updateDailyStat(transform: (DailyStatEntity) -> DailyStatEntity) {
        val key = todayKey
        val current = db.dailyStatDao().getDay(key) ?: DailyStatEntity(dateKey = key)
        db.dailyStatDao().upsert(transform(current))
    }

    fun showTicker(
        tone: TickerTone,
        text: String,
        durationMs: Long = 2600L,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        val msg = TickerMessage(
            id = tickerSeq.getAndIncrement(),
            text = text,
            tone = tone,
            actionLabel = actionLabel,
            onAction = onAction,
            durationMs = durationMs
        )
        _tickerQueue.update { q ->
            if (q.lastOrNull()?.text == text) q else (q + msg).takeLast(5)
        }
    }

    fun dismissTicker(id: Long) {
        _tickerQueue.update { q -> q.filterNot { it.id == id } }
    }

    private suspend fun restoreSavedSession() {
        val saved = withContext(Dispatchers.IO) { db.tabDao().getSavedNormalTabs() }
        if (saved.isNotEmpty()) {
            val restored = saved.map {
                BrowserTab(
                    id = it.id,
                    url = it.url,
                    title = it.title,
                    isPrivate = false,
                    isPinned = it.isPinned,
                    groupName = it.groupName,
                    sortOrder = it.sortOrder,
                    thumbnailPath = it.thumbnailPath,
                    lastActiveAt = it.lastActiveAt
                )
            }
            _tabs.value = restored
            val mostRecent = restored.maxByOrNull { it.lastActiveAt } ?: restored.first()
            _activeTabId.value = mostRecent.id
        } else {
            newTab(url = BuiltInData.START_URL, isPrivate = false)
        }
    }

    fun setUnlocked(unlocked: Boolean) {
        _isUnlocked.value = unlocked
    }

    fun openPanel(panel: BrowserPanel) {
        _activePanel.value = panel
        if (panel != BrowserPanel.None) {
            _isCommandFocused.value = false
        }
        if (panel == BrowserPanel.Diagnostics || panel == BrowserPanel.Settings) {
            _filterStats.value = adBlockEngine.getStats()
        }
        if (panel == BrowserPanel.ClearData) {
            refreshDataSizes()
        }
    }

    fun openSettings(category: String? = null) {
        _settingsInitialCategory.value = category
        openPanel(BrowserPanel.Settings)
    }

    fun closePanel() {
        _activePanel.value = BrowserPanel.None
        _settingsInitialCategory.value = null
    }

    fun refreshDataSizes() {
        viewModelScope.launch(Dispatchers.IO) {
            _dataSizes.value = webViewPool.measureBrowsingDataSizes()
        }
    }

    fun triggerTutorialReplay(show: Boolean) {
        _showTutorialReplay.value = show
    }

    fun completeTutorial() {
        _showTutorialReplay.value = false
        setBoolPref("tutorial_done", true)
    }

    fun focusCommandBar(initialText: String? = null) {
        val current = focusedTab()
        val seed = initialText ?: if (current?.url == BuiltInData.START_URL) "" else current?.url.orEmpty()
        _commandInput.value = seed
        _isCommandFocused.value = true
        _toolbarVisible.value = true
        updateSuggestions(seed)
    }

    fun dismissCommandBar() {
        _isCommandFocused.value = false
        _suggestions.value = emptyList()
    }

    fun onCommandInputChange(value: String) {
        _commandInput.value = value
        updateSuggestions(value)
    }

    private fun updateSuggestions(query: String) {
        suggestionJob?.cancel()
        suggestionJob = viewModelScope.launch {
            val q = query.trim()
            val results = ArrayList<CommandSuggestion>()

            if (q.startsWith(":")) {
                CommandParser.allCommands
                    .filter { it.command.startsWith(q, ignoreCase = true) || (q.length > 1 && it.description.contains(q.drop(1), ignoreCase = true)) }
                    .take(8)
                    .forEach {
                        results.add(
                            CommandSuggestion(
                                kind = SuggestionKind.COMMAND,
                                title = it.syntax,
                                subtitle = it.description,
                                insertText = it.command
                            )
                        )
                    }
                _suggestions.value = results
                return@launch
            }

            if (q.startsWith("!")) {
                val bangQuery = q.substring(1).substringBefore(" ")
                searchEngines.value
                    .filter { it.bang.startsWith(bangQuery, ignoreCase = true) || it.name.contains(bangQuery, ignoreCase = true) }
                    .take(8)
                    .forEach {
                        results.add(
                            CommandSuggestion(
                                kind = SuggestionKind.BANG,
                                title = "!${it.bang}",
                                subtitle = it.name,
                                insertText = "!${it.bang} "
                            )
                        )
                    }
                _suggestions.value = results
                return@launch
            }

            if (q.isNotEmpty()) {
                _tabs.value
                    .filter { it.url != BuiltInData.START_URL && (it.title.contains(q, true) || it.url.contains(q, true)) }
                    .take(3)
                    .forEach {
                        results.add(
                            CommandSuggestion(
                                kind = SuggestionKind.OPEN_TAB,
                                title = it.title.ifBlank { it.url },
                                subtitle = if (it.isPrivate) "private tab · ${CommandParser.extractHost(it.url)}" else "open tab · ${CommandParser.extractHost(it.url)}",
                                insertText = it.url,
                                tabId = it.id
                            )
                        )
                    }

                bookmarks.value
                    .filter { it.title.contains(q, true) || it.url.contains(q, true) }
                    .take(3)
                    .forEach {
                        results.add(
                            CommandSuggestion(
                                kind = SuggestionKind.BOOKMARK,
                                title = it.title.ifBlank { it.url },
                                subtitle = "bookmark · ${CommandParser.extractHost(it.url)}",
                                insertText = it.url
                            )
                        )
                    }

                val histMatches = withContext(Dispatchers.IO) { db.historyDao().search(q) }
                histMatches
                    .distinctBy { it.url }
                    .take(4)
                    .forEach {
                        results.add(
                            CommandSuggestion(
                                kind = SuggestionKind.HISTORY,
                                title = it.title.ifBlank { it.url },
                                subtitle = it.url,
                                insertText = it.url
                            )
                        )
                    }

                if (CommandParser.looksLikeUrl(q)) {
                    results.add(
                        CommandSuggestion(
                            kind = SuggestionKind.DIRECT_URL,
                            title = q,
                            subtitle = "open address",
                            insertText = q
                        )
                    )
                }

                _suggestions.value = results.toList()

                val tab = focusedTab()
                val s = settings.value
                if (s.searchSuggestionsEnabled && tab?.isPrivate != true && !CommandParser.looksLikeUrl(q) && q.length >= 2) {
                    delay(140)
                    val engine = searchEngines.value.firstOrNull { it.id == s.defaultSearchEngineId }
                    val suggestTpl = engine?.suggestUrlTemplate.orEmpty()
                    if (suggestTpl.isNotBlank()) {
                        val remote = app.suggestionClient.fetchSuggestions(q, suggestTpl)
                        val merged = results.toMutableList()
                        remote.take(5).forEach { term ->
                            if (merged.none { it.kind == SuggestionKind.SEARCH && it.insertText.equals(term, true) }) {
                                merged.add(
                                    CommandSuggestion(
                                        kind = SuggestionKind.SEARCH,
                                        title = term,
                                        subtitle = "search ${engine?.name ?: ""}",
                                        insertText = term
                                    )
                                )
                            }
                        }
                        _suggestions.value = merged
                    }
                }
            } else {
                bookmarks.value.take(4).forEach {
                    results.add(
                        CommandSuggestion(
                            kind = SuggestionKind.BOOKMARK,
                            title = it.title.ifBlank { it.url },
                            subtitle = CommandParser.extractHost(it.url),
                            insertText = it.url
                        )
                    )
                }
                _suggestions.value = results
            }
        }
    }

    fun submitCommand(rawInput: String) {
        val action = CommandParser.parseInput(
            rawInput = rawInput,
            engines = searchEngines.value,
            defaultEngineId = settings.value.defaultSearchEngineId,
            httpsFirst = settings.value.httpsFirst
        )
        dismissCommandBar()
        executeHopAction(action)
    }

    fun executeHopAction(action: HopAction) {
        val current = focusedTab()
        when (action) {
            is HopAction.Navigate -> {
                val targetId = current?.id ?: newTab(action.url, false)
                navigateTab(targetId, action.url)
            }
            HopAction.NewTab -> newTab(BuiltInData.START_URL, isPrivate = false)
            HopAction.NewPrivateTab -> newTab(BuiltInData.START_URL, isPrivate = true)
            HopAction.CloseTab -> current?.let { closeTab(it.id) }
            HopAction.OpenTabs -> openPanel(BrowserPanel.Tabs)
            HopAction.OpenThemeStudio -> openPanel(BrowserPanel.ThemeStudio)
            HopAction.OpenStats -> openPanel(BrowserPanel.Stats)
            HopAction.OpenTrail -> openTabHistory()
            HopAction.OpenRouteSettings -> openSettings("route")
            HopAction.OpenQrScan -> openPanel(BrowserPanel.QrScan)
            HopAction.ToggleSplitView -> toggleSplitView()
            HopAction.ToggleFocusMode -> toggleFocusMode()
            HopAction.OpenHistory -> openPanel(BrowserPanel.History)
            HopAction.OpenBookmarks -> openPanel(BrowserPanel.Bookmarks)
            HopAction.OpenDownloads -> openPanel(BrowserPanel.Downloads)
            is HopAction.FindInPage -> {
                if (current != null && current.url != BuiltInData.START_URL) {
                    _findBarVisible.value = true
                    _findQuery.value = action.query
                    if (action.query.isNotBlank()) {
                        webViewPool.findInPage(current.id, action.query)
                    }
                }
            }
            HopAction.ToggleReader -> toggleReaderMode()
            HopAction.ToggleDesktop -> toggleDesktopMode()
            HopAction.ToggleForceDark -> toggleForceDarkMode()
            is HopAction.SwitchTheme -> {
                val target = HopThemeId.fromId(action.themeName)
                viewModelScope.launch {
                    preferences.setTheme(target)
                    showTicker(TickerTone.SUCCESS, "theme -> ${target.displayName}")
                }
            }
            HopAction.ClearDataPrompt -> openPanel(BrowserPanel.ClearData)
            HopAction.ShowQr -> openPanel(BrowserPanel.QrShow)
            HopAction.SharePage -> {
                val url = current?.url?.takeIf { it != BuiltInData.START_URL } ?: return
                _events.tryEmit(UiEvent.ShareUrl(url, current.title))
            }
            HopAction.SavePdf -> {
                val tab = current
                val wv = tab?.let { webViewPool.getExistingWebView(it.id) }
                if (tab != null && wv != null && tab.url != BuiltInData.START_URL) {
                    _events.tryEmit(UiEvent.PrintPdf(wv, tab.title.ifBlank { "hop_page" }))
                } else {
                    showTicker(TickerTone.WARNING, "open a web page first")
                }
            }
            HopAction.PanicShredPrivate -> panicShredPrivateSession()
            HopAction.ToggleMuteTab -> current?.let { toggleTabMuted(it.id) }
            HopAction.OpenSecuritySettings -> openSettings("privacy")
            HopAction.ShowHelp -> openPanel(BrowserPanel.Help)
        }
    }

    fun runGestureAction(action: GestureAction) {
        when (action) {
            GestureAction.DISABLED -> Unit
            GestureAction.SWITCH_TABS -> switchTabRelative(1)
            GestureAction.OPEN_TABS -> openPanel(BrowserPanel.Tabs)
            GestureAction.QUICK_ACTIONS -> openPanel(BrowserPanel.QuickActions)
            GestureAction.TAB_TRAIL -> openTabHistory()
            GestureAction.NEW_TAB -> newTab(BuiltInData.START_URL, isPrivate = false)
            GestureAction.CLOSE_TAB -> focusedTab()?.let { closeTab(it.id) }
            GestureAction.READER_MODE -> toggleReaderMode()
            GestureAction.FOCUS_MODE -> toggleFocusMode()
            GestureAction.URL_OPTIONS -> focusCommandBar(null)
        }
    }

    fun runQuickAction(action: QuickActionId) {
        when (action) {
            QuickActionId.NEW_TAB -> newTab(BuiltInData.START_URL, false)
            QuickActionId.PRIVATE -> newTab(BuiltInData.START_URL, true)
            QuickActionId.BOOKMARK -> toggleBookmarkCurrent()
            QuickActionId.READER -> toggleReaderMode()
            QuickActionId.SPLIT -> toggleSplitView()
            QuickActionId.QR -> openPanel(BrowserPanel.QrScan)
            QuickActionId.FOCUS -> toggleFocusMode()
            QuickActionId.TRAIL -> openTabHistory()
            QuickActionId.DOWNLOADS -> openPanel(BrowserPanel.Downloads)
            QuickActionId.STUDIO -> openPanel(BrowserPanel.ThemeStudio)
            QuickActionId.SETTINGS -> openSettings(null)
        }
    }

    fun focusedTab(): BrowserTab? {
        if (_splitTabId.value != null && _focusedSplitPane.value == 1) {
            return splitTab.value ?: activeTab.value
        }
        return activeTab.value
    }

    fun newTab(url: String = BuiltInData.START_URL, isPrivate: Boolean = false, select: Boolean = true): String {
        val id = UUID.randomUUID().toString()
        val maxOrder = (_tabs.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val tab = BrowserTab(
            id = id,
            url = url,
            title = if (url == BuiltInData.START_URL) (if (isPrivate) "private" else "start") else url,
            isPrivate = isPrivate,
            sortOrder = maxOrder
        )
        _tabs.update { it + tab }
        if (select) {
            _lastTabSwitchDirection.value = 0
            _activeTabId.value = id
            _toolbarVisible.value = true
            _focusedSplitPane.value = 0
        }
        persistNormalTabs()
        if (url != BuiltInData.START_URL) {
            webViewPool.getOrCreateWebView(id, url, isPrivate)
        }
        showTicker(
            tone = TickerTone.INFO,
            text = if (isPrivate) "opened private tab" else "tab opened · ${CommandParser.extractHost(url).ifBlank { "start" }}"
        )
        return id
    }

    fun duplicateTab(tabId: String) {
        val source = _tabs.value.firstOrNull { it.id == tabId } ?: return
        newTab(url = source.url, isPrivate = source.isPrivate, select = true)
    }

    fun selectTab(tabId: String, direction: Int = 0) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        _lastTabSwitchDirection.value = direction
        _activeTabId.value = target.id
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(lastActiveAt = System.currentTimeMillis()) else it }
        }
        _toolbarVisible.value = true
        _findBarVisible.value = false
        persistNormalTabs()
    }

    fun switchTabRelative(delta: Int) {
        val list = _tabs.value
        if (list.size <= 1) return
        val currentIdx = list.indexOfFirst { it.id == _activeTabId.value }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta + list.size) % list.size
        selectTab(list[nextIdx].id, direction = if (delta >= 0) 1 else -1)
    }

    fun closeTab(tabId: String) {
        val currentList = _tabs.value
        val target = currentList.firstOrNull { it.id == tabId } ?: return
        if (!target.isPrivate) {
            _recentlyClosedTabs.update { list -> (listOf(target) + list).take(12) }
        }
        if (_splitTabId.value == tabId) {
            _splitTabId.value = null
            _focusedSplitPane.value = 0
        }
        webViewPool.destroyTab(tabId)
        _perTabBlockedRequests.update { it - tabId }

        val remaining = currentList.filterNot { it.id == tabId }
        _tabs.value = remaining
        viewModelScope.launch(Dispatchers.IO) { db.tabDao().deleteTab(tabId) }

        if (target.isPrivate && remaining.none { it.isPrivate }) {
            webViewPool.clearPrivateProfileData()
        }

        if (remaining.isEmpty()) {
            newTab(BuiltInData.START_URL, isPrivate = false)
        } else if (_activeTabId.value == tabId) {
            val next = remaining.maxByOrNull { it.lastActiveAt } ?: remaining.first()
            _lastTabSwitchDirection.value = 0
            _activeTabId.value = next.id
        }
        if (!target.isPrivate) {
            showTicker(
                tone = TickerTone.INFO,
                text = "tab closed · ${target.title.take(24)}",
                durationMs = 3800L,
                actionLabel = "undo",
                onAction = { restoreClosedTab(target.id) }
            )
        }
    }

    fun closeTabs(tabIds: Set<String>) {
        if (tabIds.isEmpty()) return
        val targets = _tabs.value.filter { it.id in tabIds }
        val nonPrivate = targets.filterNot { it.isPrivate }
        if (nonPrivate.isNotEmpty()) {
            _recentlyClosedTabs.update { (nonPrivate.reversed() + it).take(12) }
        }
        targets.forEach { webViewPool.destroyTab(it.id) }
        _perTabBlockedRequests.update { map -> map.filterKeys { it !in tabIds } }
        if (_splitTabId.value in tabIds) _splitTabId.value = null
        val remaining = _tabs.value.filterNot { it.id in tabIds }
        _tabs.value = remaining
        viewModelScope.launch(Dispatchers.IO) {
            tabIds.forEach { db.tabDao().deleteTab(it) }
        }
        if (remaining.none { it.isPrivate }) {
            webViewPool.clearPrivateProfileData()
        }
        if (remaining.isEmpty()) {
            newTab(BuiltInData.START_URL, isPrivate = false)
        } else if (_activeTabId.value in tabIds) {
            _lastTabSwitchDirection.value = 0
            _activeTabId.value = remaining.first().id
        }
        showTicker(TickerTone.INFO, "closed ${targets.size} tabs")
    }

    fun closeAllTabs() {
        val allIds = _tabs.value.map { it.id }.toSet()
        closeTabs(allIds)
    }

    fun restoreClosedTab(tabId: String? = null) {
        val list = _recentlyClosedTabs.value
        val target = if (tabId == null) list.firstOrNull() else list.firstOrNull { it.id == tabId }
        if (target == null) return
        _recentlyClosedTabs.update { it.filterNot { item -> item.id == target.id } }
        val restored = target.copy(id = UUID.randomUUID().toString(), lastActiveAt = System.currentTimeMillis())
        _tabs.update { it + restored }
        _lastTabSwitchDirection.value = 0
        _activeTabId.value = restored.id
        persistNormalTabs()
        showTicker(TickerTone.SUCCESS, "restored -> ${restored.title.take(24)}")
    }

    fun togglePinTab(tabId: String) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(isPinned = !it.isPinned) else it }
                .sortedWith(compareByDescending<BrowserTab> { it.isPinned }.thenBy { it.sortOrder })
        }
        persistNormalTabs()
    }

    fun setTabGroup(tabId: String, groupName: String) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(groupName = groupName.trim()) else it }
        }
        persistNormalTabs()
    }

    fun setGroupForTabs(tabIds: Set<String>, groupName: String) {
        _tabs.update { list ->
            list.map { if (it.id in tabIds) it.copy(groupName = groupName.trim()) else it }
        }
        persistNormalTabs()
    }

    fun moveTab(tabId: String, delta: Int) {
        val list = _tabs.value.toMutableList()
        val idx = list.indexOfFirst { it.id == tabId }
        if (idx < 0) return
        val newIdx = (idx + delta).coerceIn(0, list.lastIndex)
        if (idx == newIdx) return
        val item = list.removeAt(idx)
        list.add(newIdx, item)
        _tabs.value = list.mapIndexed { index, t -> t.copy(sortOrder = index) }
        persistNormalTabs()
    }

    fun closeAllPrivateTabs() {
        val privIds = _tabs.value.filter { it.isPrivate }.map { it.id }
        privIds.forEach { webViewPool.destroyTab(it) }
        webViewPool.clearPrivateProfileData()
        val remaining = _tabs.value.filterNot { it.isPrivate }
        _tabs.value = remaining
        if (_splitTabId.value in privIds) _splitTabId.value = null
        if (remaining.isEmpty()) {
            newTab(BuiltInData.START_URL, isPrivate = false)
        } else if (privIds.contains(_activeTabId.value)) {
            _lastTabSwitchDirection.value = 0
            _activeTabId.value = remaining.first().id
        }
        showTicker(TickerTone.INFO, "private tabs cleared")
    }

    fun panicShredPrivateSession() {
        val privIds = _tabs.value.filter { it.isPrivate }.map { it.id }.toSet()
        privIds.forEach { webViewPool.destroyTab(it) }
        webViewPool.clearPrivateProfileData()
        webViewPool.clearAllBrowsingWebData(
            clearCookies = true,
            clearCache = true,
            clearSiteStorage = true,
            clearFormData = true
        )
        _perTabBlockedRequests.update { map -> map.filterKeys { it !in privIds } }
        val remaining = _tabs.value.filterNot { it.isPrivate }
        _tabs.value = remaining
        if (_splitTabId.value in privIds) {
            _splitTabId.value = null
            _focusedSplitPane.value = 0
        }
        if (remaining.isEmpty()) {
            newTab(BuiltInData.START_URL, isPrivate = false)
        } else if (_activeTabId.value in privIds) {
            _lastTabSwitchDirection.value = 0
            _activeTabId.value = remaining.first().id
        }
        showTicker(TickerTone.SUCCESS, "private session shredded")
    }

    // --- Split View ---
    fun toggleSplitView() {
        if (_splitTabId.value != null) {
            closeSplitView()
            return
        }
        val primaryId = _activeTabId.value
        val candidate = _tabs.value.firstOrNull { it.id != primaryId }
        val secondId = candidate?.id ?: newTab(BuiltInData.START_URL, isPrivate = false, select = false)
        _splitTabId.value = secondId
        _focusedSplitPane.value = 1
        showTicker(TickerTone.INFO, "split view active")
    }

    fun openUrlInSplit(url: String) {
        val secondId = newTab(url = url, isPrivate = activeTab.value?.isPrivate == true, select = false)
        _splitTabId.value = secondId
        _focusedSplitPane.value = 1
        showTicker(TickerTone.SUCCESS, "opened in split")
    }

    fun setSplitRatio(ratio: Float) {
        _splitRatio.value = ratio.coerceIn(0.25f, 0.75f)
    }

    fun focusSplitPane(paneIndex: Int) {
        _focusedSplitPane.value = paneIndex.coerceIn(0, 1)
    }

    fun swapSplitPanes() {
        val a = _activeTabId.value ?: return
        val b = _splitTabId.value ?: return
        _activeTabId.value = b
        _splitTabId.value = a
    }

    fun closeSplitView() {
        _splitTabId.value = null
        _focusedSplitPane.value = 0
        showTicker(TickerTone.INFO, "split view closed")
    }

    fun toggleFocusMode() {
        val next = !settings.value.focusMode
        setBoolPref("focus_mode", next)
        showTicker(TickerTone.INFO, if (next) "focus mode on" else "focus mode off")
    }

    // --- Link Peek ---
    fun dismissLinkPeek() {
        _linkPeekTarget.value = null
    }

    fun openLinkPeekHere(url: String) {
        val targetId = focusedTab()?.id ?: newTab(url, false)
        navigateTab(targetId, url)
    }

    fun openLinkPeekBackground(url: String) {
        val isPriv = focusedTab()?.isPrivate == true
        newTab(url = url, isPrivate = isPriv, select = false)
        showTicker(TickerTone.SUCCESS, "opened in background")
    }

    // --- Navigation ---
    fun navigateTab(tabId: String, url: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        _perTabBlockedRequests.update { it - tabId }
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) it.copy(url = url, errorState = null, blockedCount = 0)
                else it
            }
        }
        persistNormalTabs()
        if (url != BuiltInData.START_URL) {
            webViewPool.getOrCreateWebView(tabId, url, tab.isPrivate)
            webViewPool.loadUrl(tabId, url, tab.isPrivate)
        }
    }

    fun goBack(): Boolean {
        val tab = focusedTab() ?: return false
        if (_findBarVisible.value) {
            closeFindBar()
            return true
        }
        if (tab.url == BuiltInData.START_URL) return false
        return webViewPool.goBack(tab.id)
    }

    fun reloadOrStop() {
        val tab = focusedTab() ?: return
        if (tab.url == BuiltInData.START_URL) return
        if (tab.isLoading) {
            webViewPool.stopLoading(tab.id)
        } else {
            webViewPool.reload(tab.id)
        }
    }

    fun openTabHistory() {
        val tab = focusedTab() ?: return
        if (tab.url == BuiltInData.START_URL) {
            showTicker(TickerTone.INFO, "no trail on start page")
            return
        }
        _tabHistoryEntries.value = webViewPool.getBackForwardHistory(tab.id)
        openPanel(BrowserPanel.TabHistory)
    }

    fun jumpToTabHistoryIndex(index: Int) {
        val tab = focusedTab() ?: return
        webViewPool.goToHistoryIndex(tab.id, index)
        closePanel()
    }

    fun toggleDesktopMode() {
        val tab = focusedTab() ?: return
        val next = !tab.desktopMode
        _tabs.update { list -> list.map { if (it.id == tab.id) it.copy(desktopMode = next) else it } }
        webViewPool.setTabOverrides(tab.id, next, tab.forceDark, tab.isPrivate)
        if (tab.url != BuiltInData.START_URL) webViewPool.reload(tab.id)
        showTicker(TickerTone.INFO, if (next) "desktop site -> on" else "mobile site -> on")
    }

    fun toggleForceDarkMode() {
        val tab = focusedTab() ?: return
        val next = !tab.forceDark
        _tabs.update { list -> list.map { if (it.id == tab.id) it.copy(forceDark = next) else it } }
        webViewPool.setTabOverrides(tab.id, tab.desktopMode, next, tab.isPrivate)
        showTicker(TickerTone.INFO, if (next) "dark page -> on" else "dark page -> off")
    }

    fun toggleTabMuted(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        val next = !tab.isMuted
        _tabs.update { list -> list.map { if (it.id == tabId) it.copy(isMuted = next) else it } }
        webViewPool.setTabMuted(tabId, next)
        showTicker(TickerTone.INFO, if (next) "tab audio muted" else "tab audio unmuted")
    }

    fun proceedHttpOnce(tabId: String, host: String, url: String) {
        webViewPool.allowHttpOnce(host)
        navigateTab(tabId, url)
    }

    fun resolveExternalAppPrompt(allow: Boolean, loadFallback: Boolean = false) {
        val prompt = _pendingExternalAppPrompt.value ?: return
        _pendingExternalAppPrompt.value = null
        if (allow) {
            _events.tryEmit(UiEvent.OpenExternalIntent(prompt.intent))
        } else if (loadFallback && !prompt.fallbackUrl.isNullOrBlank()) {
            navigateTab(prompt.tabId, prompt.fallbackUrl)
        }
    }

    fun toggleBookmarkCurrent() {
        val tab = focusedTab() ?: return
        if (tab.url == BuiltInData.START_URL) return
        viewModelScope.launch {
            val existing = db.bookmarkDao().findByUrl(tab.url)
            if (existing != null) {
                db.bookmarkDao().deleteById(existing.id)
                showTicker(TickerTone.INFO, "removed from bookmarks")
            } else {
                db.bookmarkDao().insert(
                    BookmarkEntity(title = tab.title.ifBlank { tab.url }, url = tab.url)
                )
                showTicker(
                    tone = TickerTone.SUCCESS,
                    text = "saved -> bookmarks",
                    actionLabel = "open",
                    onAction = { openPanel(BrowserPanel.Bookmarks) }
                )
            }
        }
    }

    fun addOrUpdateBookmark(title: String, url: String, folder: String) {
        viewModelScope.launch {
            val existing = db.bookmarkDao().findByUrl(url)
            if (existing != null) {
                db.bookmarkDao().update(existing.copy(title = title, folder = folder.ifBlank { "default" }))
            } else {
                db.bookmarkDao().insert(BookmarkEntity(title = title, url = url, folder = folder.ifBlank { "default" }))
            }
            showTicker(TickerTone.SUCCESS, "saved -> bookmarks")
        }
    }

    fun updateBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.bookmarkDao().update(bookmark)
            showTicker(TickerTone.SUCCESS, "bookmark updated")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.bookmarkDao().deleteById(id) }
    }

    fun deleteBookmarksByIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.bookmarkDao().deleteByIds(ids)
            showTicker(TickerTone.INFO, "deleted ${ids.size} bookmarks")
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.historyDao().deleteById(id) }
    }

    fun deleteHistoryByIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.historyDao().deleteByIds(ids)
            showTicker(TickerTone.INFO, "deleted ${ids.size} history items")
        }
    }

    fun clearHistoryAll() {
        viewModelScope.launch(Dispatchers.IO) {
            db.historyDao().clearAll()
            showTicker(TickerTone.INFO, "history cleared")
        }
    }

    fun toggleSiteAllowlist(host: String) {
        if (host.isBlank()) return
        viewModelScope.launch {
            val clean = host.lowercase().removePrefix("www.")
            val current = db.siteRuleDao().getRule(clean)
            val nextAllow = !(current?.adBlockAllowlisted ?: false)
            db.siteRuleDao().upsert(
                (current ?: SiteRuleEntity(host = clean)).copy(
                    adBlockAllowlisted = nextAllow,
                    updatedAt = System.currentTimeMillis()
                )
            )
            showTicker(TickerTone.INFO, if (nextAllow) "shield off -> $clean" else "shield on -> $clean")
        }
    }

    fun reportBrokenPage(host: String) {
        val tab = focusedTab()
        val blocked = tab?.let { _perTabBlockedRequests.value[it.id].orEmpty() }.orEmpty()
        val s = settings.value
        val rs = routeState.value
        val stats = adBlockEngine.getStats()
        val report = buildString {
            appendLine("=== HOP Broken Page Diagnostic ===")
            appendLine("Host: ${host.ifBlank { "start" }}")
            appendLine("URL: ${tab?.url.orEmpty()}")
            appendLine("AdBlock: ${s.adBlockEnabled} | Route: ${rs.mode.id} (${rs.status.name})")
            appendLine("Filter rules: ${stats.domainRuleCount} domains, ${stats.pathRuleCount} paths, remote=${stats.usingRemoteLists}")
            appendLine("Blocked on tab (${blocked.size}):")
            blocked.take(25).forEach { req ->
                appendLine("  - [${req.host}] ${req.url}")
            }
        }
        _events.tryEmit(UiEvent.CopyText(report))
        showTicker(TickerTone.SUCCESS, "copied broken-page log")
    }

    fun toggleReaderMode() {
        val tab = focusedTab() ?: return
        if (tab.url == BuiltInData.START_URL) {
            showTicker(TickerTone.WARNING, "open a web page first")
            return
        }
        if (_activePanel.value == BrowserPanel.Reader) {
            closePanel()
            return
        }
        webViewPool.extractReadableArticle(tab.id) { title, byline, siteName, content ->
            if (content.isBlank()) {
                showTicker(TickerTone.WARNING, "no readable article found")
            } else {
                _readerArticle.value = ReaderArticle(
                    title = title.ifBlank { tab.title },
                    byline = byline,
                    siteName = siteName.ifBlank { CommandParser.extractHost(tab.url) },
                    url = tab.url,
                    content = content
                )
                openPanel(BrowserPanel.Reader)
            }
        }
    }

    // --- Shared TTS Read-Aloud Controller ---
    fun toggleTtsForCurrentArticle() {
        val art = _readerArticle.value ?: return
        if (_ttsActive.value) {
            pauseOrResumeTts()
            return
        }
        startTts(art.title, "${art.title}. ${art.content}".take(3900))
    }

    private fun startTts(title: String, speechText: String) {
        _ttsTitle.value = title
        ttsTextCache = speechText
        _ttsActive.value = true
        _ttsPaused.value = false

        val speakBlock = {
            ttsEngine?.setSpeechRate(_ttsRate.value)
            ttsEngine?.speak(ttsTextCache, TextToSpeech.QUEUE_FLUSH, null, "hop_reader")
        }

        if (ttsEngine != null && ttsReady) {
            speakBlock()
        } else {
            ttsEngine = TextToSpeech(app) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsEngine?.language = Locale.getDefault()
                    ttsEngine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            _ttsActive.value = false
                            _ttsPaused.value = false
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _ttsActive.value = false
                            _ttsPaused.value = false
                        }
                    })
                    ttsReady = true
                    speakBlock()
                } else {
                    _ttsActive.value = false
                    showTicker(TickerTone.ERROR, "tts unavailable on device")
                }
            }
        }
    }

    fun pauseOrResumeTts() {
        if (!_ttsActive.value) return
        if (_ttsPaused.value) {
            _ttsPaused.value = false
            if (ttsReady) {
                ttsEngine?.setSpeechRate(_ttsRate.value)
                ttsEngine?.speak(ttsTextCache, TextToSpeech.QUEUE_FLUSH, null, "hop_reader")
            }
        } else {
            _ttsPaused.value = true
            ttsEngine?.stop()
        }
    }

    fun stopTts() {
        ttsEngine?.stop()
        _ttsActive.value = false
        _ttsPaused.value = false
    }

    fun cycleTtsRate() {
        val next = when (_ttsRate.value) {
            1.0f -> 1.25f
            1.25f -> 1.5f
            1.5f -> 0.85f
            else -> 1.0f
        }
        _ttsRate.value = next
        if (_ttsActive.value && !_ttsPaused.value && ttsReady) {
            ttsEngine?.setSpeechRate(next)
            ttsEngine?.speak(ttsTextCache, TextToSpeech.QUEUE_FLUSH, null, "hop_reader")
        }
    }

    fun saveCurrentPageOffline() {
        val tab = focusedTab() ?: return
        if (tab.url == BuiltInData.START_URL) return
        webViewPool.extractReadableArticle(tab.id) { title, byline, siteName, content ->
            viewModelScope.launch(Dispatchers.IO) {
                val safeContent = content.ifBlank { tab.title }
                val file = File(File(app.filesDir, "offline").apply { mkdirs() }, "page_${System.currentTimeMillis()}.txt")
                file.writeText(safeContent)
                db.readingListDao().insert(
                    ReadingListEntity(
                        title = title.ifBlank { tab.title },
                        url = tab.url,
                        byline = byline,
                        siteName = siteName.ifBlank { CommandParser.extractHost(tab.url) },
                        textContent = safeContent,
                        filePath = file.absolutePath
                    )
                )
                showTicker(TickerTone.SUCCESS, "saved -> reading list")
            }
        }
    }

    fun openOfflineArticle(item: ReadingListEntity) {
        val text = item.textContent.ifBlank {
            item.filePath?.let { path -> runCatching { File(path).readText() }.getOrNull() }.orEmpty()
        }
        _readerArticle.value = ReaderArticle(
            title = item.title,
            byline = item.byline,
            siteName = item.siteName,
            url = item.url,
            content = text,
            savedOfflineId = item.id
        )
        openPanel(BrowserPanel.Reader)
    }

    fun toggleReadingListRead(id: Long, isRead: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { db.readingListDao().setRead(id, isRead) }
    }

    fun updateReadingListItem(item: ReadingListEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.readingListDao().update(item)
            showTicker(TickerTone.SUCCESS, "article updated")
        }
    }

    fun deleteReadingListById(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val item = readingList.value.firstOrNull { it.id == id }
            item?.filePath?.let { runCatching { File(it).delete() } }
            db.readingListDao().deleteById(id)
        }
    }

    fun deleteReadingListByIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            readingList.value.filter { it.id in ids }.forEach { item ->
                item.filePath?.let { runCatching { File(it).delete() } }
            }
            db.readingListDao().deleteByIds(ids)
            showTicker(TickerTone.INFO, "deleted ${ids.size} saved items")
        }
    }

    fun translateCurrentPage() {
        val tab = focusedTab() ?: return
        if (tab.url == BuiltInData.START_URL) return
        val encoded = URLEncoder.encode(tab.url, StandardCharsets.UTF_8.toString())
        val translateUrl = "https://translate.google.com/translate?sl=auto&tl=en&u=$encoded"
        navigateTab(tab.id, translateUrl)
        closePanel()
    }

    fun openFindBar(initial: String = "") {
        _findBarVisible.value = true
        _findQuery.value = initial
        closePanel()
    }

    fun updateFindQuery(q: String) {
        _findQuery.value = q
        val tab = focusedTab() ?: return
        webViewPool.findInPage(tab.id, q)
    }

    fun findNext(forward: Boolean) {
        val tab = focusedTab() ?: return
        webViewPool.findNext(tab.id, forward)
    }

    fun closeFindBar() {
        _findBarVisible.value = false
        _findQuery.value = ""
        _findMatchState.value = 0 to 0
        focusedTab()?.let { webViewPool.clearFind(it.id) }
    }

    fun saveSpeedDialFull(
        id: Long?,
        title: String,
        url: String,
        folder: String,
        iconType: String,
        iconValue: String,
        iconColorHex: String,
        bgColorHex: String,
        position: Int
    ) {
        val normalized = CommandParser.normalizeUrl(url.trim(), settings.value.httpsFirst)
        viewModelScope.launch(Dispatchers.IO) {
            val currentList = db.speedDialDao().getAll().toMutableList()
            val cleanTitle = title.trim().ifBlank { CommandParser.extractHost(normalized).ifBlank { normalized } }
            val cleanFolder = folder.trim().ifBlank { "general" }
            if (id != null && id > 0) {
                val idx = currentList.indexOfFirst { it.id == id }
                if (idx >= 0) currentList.removeAt(idx)
                val clampedPos = position.coerceIn(0, currentList.size)
                val updated = SpeedDialEntity(
                    id = id,
                    title = cleanTitle,
                    url = normalized,
                    sortOrder = clampedPos,
                    folder = cleanFolder,
                    iconType = iconType,
                    iconValue = iconValue,
                    iconColorHex = iconColorHex,
                    bgColorHex = bgColorHex
                )
                currentList.add(clampedPos, updated)
                currentList.forEachIndexed { index, entity ->
                    db.speedDialDao().update(entity.copy(sortOrder = index))
                }
            } else {
                val clampedPos = position.coerceIn(0, currentList.size)
                val insertedId = db.speedDialDao().insert(
                    SpeedDialEntity(
                        title = cleanTitle,
                        url = normalized,
                        sortOrder = clampedPos,
                        folder = cleanFolder,
                        iconType = iconType,
                        iconValue = iconValue,
                        iconColorHex = iconColorHex,
                        bgColorHex = bgColorHex
                    )
                )
                val reloaded = db.speedDialDao().getAll().toMutableList()
                val newItem = reloaded.firstOrNull { it.id == insertedId }
                if (newItem != null) {
                    reloaded.remove(newItem)
                    reloaded.add(clampedPos.coerceIn(0, reloaded.size), newItem)
                    reloaded.forEachIndexed { index, entity ->
                        db.speedDialDao().update(entity.copy(sortOrder = index))
                    }
                }
            }
            showTicker(TickerTone.SUCCESS, "speed dial saved")
        }
    }

    fun reorderSpeedDials(orderedIds: List<Long>) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = db.speedDialDao().getAll().associateBy { it.id }
            var order = 0
            orderedIds.forEach { id ->
                current[id]?.let { entity ->
                    db.speedDialDao().update(entity.copy(sortOrder = order++))
                }
            }
            current.values.filter { it.id !in orderedIds }.forEach { entity ->
                db.speedDialDao().update(entity.copy(sortOrder = order++))
            }
        }
    }

    fun deleteSpeedDial(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.speedDialDao().deleteById(id) }
    }

    fun saveUserName(name: String, markPrompted: Boolean) {
        viewModelScope.launch {
            preferences.setUserName(name, markPrompted)
        }
    }

    fun addCustomSearchEngine(name: String, bang: String, urlTemplate: String): String? {
        val cleanBang = bang.trim().removePrefix("!").lowercase()
        if (name.isBlank() || cleanBang.isBlank() || !urlTemplate.contains("%s")) {
            return "template must include %s"
        }
        val cleanTpl = urlTemplate.trim()
        if (!cleanTpl.startsWith("http://") && !cleanTpl.startsWith("https://")) {
            return "template must start with http:// or https://"
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.searchEngineDao().upsert(
                SearchEngineEntity(
                    id = "custom_${cleanBang}_${System.currentTimeMillis()}",
                    name = name.trim(),
                    bang = cleanBang,
                    urlTemplate = cleanTpl,
                    isBuiltIn = false
                )
            )
            showTicker(TickerTone.SUCCESS, "added !$cleanBang")
        }
        return null
    }

    fun deleteCustomSearchEngine(id: String) {
        viewModelScope.launch(Dispatchers.IO) { db.searchEngineDao().deleteCustom(id) }
    }

    fun saveUserscript(script: UserscriptEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.userscriptDao().upsert(script)
            showTicker(TickerTone.SUCCESS, "saved userscript")
        }
    }

    fun toggleUserscript(id: Long, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { db.userscriptDao().setEnabled(id, enabled) }
    }

    fun deleteUserscript(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.userscriptDao().deleteById(id) }
    }

    fun updateFilterListsNow() {
        if (_isUpdatingFilters.value) return
        _isUpdatingFilters.value = true
        viewModelScope.launch {
            val result = adBlockEngine.updateRemoteLists()
            _isUpdatingFilters.value = false
            result.onSuccess { stats ->
                _filterStats.value = stats
                preferences.setLastFilterUpdateMs(System.currentTimeMillis())
                showTicker(TickerTone.SUCCESS, "filters: ${stats.domainRuleCount + stats.pathRuleCount} rules")
            }.onFailure { err ->
                db.diagnosticLogDao().insert(
                    DiagnosticLogEntity(level = "WARN", source = "Filters", message = "Filter update failed: ${err.message}")
                )
                showTicker(TickerTone.WARNING, "update failed; keeping local rules")
            }
        }
    }

    fun resetStats() {
        viewModelScope.launch(Dispatchers.IO) {
            db.dailyStatDao().clearAll()
            db.blockedDomainDao().clearAll()
            showTicker(TickerTone.INFO, "stats reset")
        }
    }

    fun clearBrowsingData(
        clearHistory: Boolean,
        clearCache: Boolean,
        clearCookies: Boolean,
        clearSiteStorage: Boolean,
        clearDownloadsList: Boolean,
        clearFormData: Boolean,
        timeRangeHours: Int
    ) {
        val sinceMs = if (timeRangeHours > 0) System.currentTimeMillis() - timeRangeHours * 3600_000L else null
        viewModelScope.launch {
            if (clearHistory) {
                withContext(Dispatchers.IO) {
                    if (sinceMs == null) db.historyDao().clearAll() else db.historyDao().deleteSince(sinceMs)
                }
            }
            if (clearDownloadsList) {
                withContext(Dispatchers.IO) {
                    if (sinceMs == null) db.downloadDao().clearAll() else db.downloadDao().deleteSince(sinceMs)
                }
            }
            withContext(Dispatchers.Main) {
                webViewPool.clearAllBrowsingWebData(
                    clearCookies = clearCookies,
                    clearCache = clearCache,
                    clearSiteStorage = clearSiteStorage,
                    clearFormData = clearFormData
                )
            }
            refreshDataSizes()
            showTicker(TickerTone.SUCCESS, "browsing data cleared")
        }
    }

    fun performClearOnExit() {
        if (settings.value.clearOnExit) {
            viewModelScope.launch(Dispatchers.IO) { db.historyDao().clearAll() }
            webViewPool.clearAllBrowsingWebData(
                clearCookies = true,
                clearCache = true,
                clearSiteStorage = true,
                clearFormData = true
            )
            webViewPool.clearPrivateProfileData()
        }
    }

    // --- Route (Direct / Secure DNS DoH / Tor + IPtProxy) ---
    fun applyRoute(
        mode: RouteMode,
        dnsPreset: DnsPreset,
        bridgeMode: TorBridgeMode,
        customBridgeLine: String
    ) {
        viewModelScope.launch {
            preferences.setString("route_mode", mode.id)
            preferences.setString("dns_preset", dnsPreset.id)
            preferences.setString("tor_bridge_mode", bridgeMode.id)
            preferences.setString("tor_custom_bridge", customBridgeLine)
            routeManager.applyRoute(mode, dnsPreset, bridgeMode, customBridgeLine)
            showTicker(TickerTone.INFO, "route -> ${mode.label}")
        }
    }

    fun retryTabWithRoute(tabId: String, mode: RouteMode) {
        val s = settings.value
        applyRoute(mode, s.dnsPreset, s.torBridgeMode, s.torCustomBridgeLine)
        viewModelScope.launch {
            val settled = routeState.first { state ->
                state.mode == mode && (state.status == RouteStatus.CONNECTED || state.status == RouteStatus.FAILED)
            }
            if (settled.status == RouteStatus.CONNECTED) {
                webViewPool.reload(tabId)
            } else if (!settled.lastError.isNullOrBlank()) {
                showTicker(TickerTone.ERROR, settled.lastError)
            }
        }
    }

    fun requestNewTorIdentity() {
        viewModelScope.launch {
            val res = routeManager.requestNewTorIdentity()
            if (res.isSuccess) {
                showTicker(TickerTone.SUCCESS, "new tor identity requested")
            } else {
                showTicker(TickerTone.ERROR, res.exceptionOrNull()?.message ?: "new identity failed")
            }
        }
    }

    fun resolveSitePermission(prompt: SitePermissionPrompt, allow: Boolean, remember: Boolean) {
        prompt.onDecision(allow, remember)
        _pendingPermissionPrompt.value = null
        if (remember) {
            viewModelScope.launch(Dispatchers.IO) {
                db.sitePermissionDao().upsert(
                    SitePermissionEntity(
                        origin = prompt.origin,
                        permissionType = prompt.permissionType,
                        granted = allow
                    )
                )
            }
        }
    }

    fun deleteSitePermission(origin: String, type: String) {
        viewModelScope.launch(Dispatchers.IO) { db.sitePermissionDao().delete(origin, type) }
    }

    fun clearDiagnosticLogs() {
        viewModelScope.launch(Dispatchers.IO) { db.diagnosticLogDao().clearAll() }
    }

    fun exportBookmarksHtmlText(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { db.bookmarkDao().getAll() }
            onReady(BackupExporter.exportBookmarksHtml(list))
        }
    }

    fun importBookmarksHtmlText(html: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val items = BackupExporter.importBookmarksHtml(html)
            items.forEach { db.bookmarkDao().insert(it) }
            showTicker(TickerTone.SUCCESS, "imported ${items.size} bookmarks")
        }
    }

    fun exportFullBackupJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = withContext(Dispatchers.IO) {
                BackupExporter.exportFullJson(
                    bookmarks = db.bookmarkDao().getAll(),
                    speedDials = db.speedDialDao().getAll(),
                    customEngines = db.searchEngineDao().getAll(),
                    userscripts = db.userscriptDao().getAll()
                )
            }
            onReady(json)
        }
    }

    fun importFullBackupJson(jsonText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val parsed = BackupExporter.importFullJson(jsonText)
                parsed.bookmarks.forEach { db.bookmarkDao().insert(it) }
                if (parsed.speedDials.isNotEmpty()) {
                    db.speedDialDao().clearAll()
                    parsed.speedDials.forEach { db.speedDialDao().insert(it) }
                }
                parsed.customEngines.forEach { db.searchEngineDao().upsert(it) }
                parsed.userscripts.forEach { db.userscriptDao().upsert(it) }
                showTicker(TickerTone.SUCCESS, "backup restored")
            }.onFailure {
                showTicker(TickerTone.ERROR, "invalid backup json")
            }
        }
    }

    // --- Theme Studio & Wallpaper ---
    fun setTheme(themeId: HopThemeId) = viewModelScope.launch {
        preferences.setTheme(themeId)
        showTicker(TickerTone.SUCCESS, "theme -> ${themeId.displayName}")
    }

    fun applyFullCustomTheme(seedHex: String, forceLight: Boolean) = viewModelScope.launch {
        preferences.setFullCustomTheme(seedHex, forceLight)
        showTicker(TickerTone.SUCCESS, "custom theme -> $seedHex")
    }

    fun saveCustomTheme(name: String, seedHex: String, forceLight: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        val cleanName = name.trim().ifBlank { "custom_${seedHex.removePrefix("#")}" }
        db.customThemeDao().upsert(
            CustomThemeEntity(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                seedHex = seedHex,
                forceLight = forceLight
            )
        )
        preferences.setFullCustomTheme(seedHex, forceLight)
        showTicker(TickerTone.SUCCESS, "saved theme -> $cleanName")
    }

    fun deleteCustomTheme(id: String) = viewModelScope.launch(Dispatchers.IO) {
        db.customThemeDao().deleteById(id)
    }

    fun applyWallpaperPalette() {
        val rawFile = File(app.filesDir, WallpaperProcessor.RAW_FILE)
        val currentPath = settings.value.wallpaperPath
        val sourcePath = when {
            rawFile.exists() -> rawFile.absolutePath
            currentPath.isNotBlank() && File(currentPath).exists() -> currentPath
            else -> ""
        }
        if (sourcePath.isBlank()) {
            showTicker(TickerTone.WARNING, "choose a wallpaper first")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = BitmapFactory.decodeFile(sourcePath) ?: return@launch
            val hex = extractWallpaperSeedHex(bmp)
            bmp.recycle()
            preferences.setCustomAccent(hex)
            showTicker(TickerTone.SUCCESS, "accent matched -> $hex")
        }
    }

    fun saveWallpaperFromUri(uri: Uri, onSavedReadyForCrop: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val rawFile = File(app.filesDir, WallpaperProcessor.RAW_FILE)
                app.contentResolver.openInputStream(uri)?.use { input ->
                    rawFile.outputStream().use { output -> input.copyTo(output) }
                } ?: error("Cannot read image")
                val s = settings.value
                val renderedPath = WallpaperProcessor.renderAndCache(
                    context = app,
                    cropScale = 1f,
                    cropOffsetX = 0f,
                    cropOffsetY = 0f,
                    blurRadius = s.wallpaperBlur
                ) ?: rawFile.absolutePath
                preferences.setWallpaperConfig(
                    path = renderedPath,
                    dim = s.wallpaperDim,
                    blur = s.wallpaperBlur,
                    cropScale = 1f,
                    cropX = 0f,
                    cropY = 0f
                )
                withContext(Dispatchers.Main) { onSavedReadyForCrop() }
                showTicker(TickerTone.SUCCESS, "wallpaper updated")
            }.onFailure {
                showTicker(TickerTone.ERROR, "failed to load image")
            }
        }
    }

    fun applyWallpaperCropAndBlur(
        dim: Float,
        blur: Float,
        cropScale: Float,
        offsetX: Float,
        offsetY: Float
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val rendered = WallpaperProcessor.renderAndCache(
                context = app,
                cropScale = cropScale,
                cropOffsetX = offsetX,
                cropOffsetY = offsetY,
                blurRadius = blur
            ) ?: settings.value.wallpaperPath
            preferences.setWallpaperConfig(
                path = rendered,
                dim = dim,
                blur = blur,
                cropScale = cropScale,
                cropX = offsetX,
                cropY = offsetY
            )
            showTicker(TickerTone.SUCCESS, "wallpaper saved")
        }
    }

    fun clearWallpaper() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(app.filesDir, WallpaperProcessor.RAW_FILE).delete() }
            runCatching { File(app.filesDir, WallpaperProcessor.RENDERED_FILE).delete() }
            runCatching { File(app.filesDir, "wallpaper.jpg").delete() }
            preferences.setWallpaperConfig("", 0.55f, 0f, 1f, 0f, 0f)
            showTicker(TickerTone.INFO, "wallpaper cleared")
        }
    }

    fun resetThemeDefaults() = viewModelScope.launch {
        preferences.resetThemeDefaults()
        showTicker(TickerTone.INFO, "theme studio reset")
    }

    fun setCustomAccent(hex: String) = viewModelScope.launch { preferences.setCustomAccent(hex) }
    fun setDefaultEngine(id: String) = viewModelScope.launch { preferences.setDefaultSearchEngine(id) }
    fun setBoolPref(key: String, value: Boolean) = viewModelScope.launch { preferences.setBoolean(key, value) }
    fun setIntPref(key: String, value: Int) = viewModelScope.launch { preferences.setInt(key, value) }
    fun setFloatPref(key: String, value: Float) = viewModelScope.launch { preferences.setFloat(key, value) }
    fun setStringPref(key: String, value: String) = viewModelScope.launch { preferences.setString(key, value) }
    fun setTabViewMode(mode: TabViewMode) = viewModelScope.launch { preferences.setString("tab_view_mode", mode.id) }
    fun setDataSaverImageMode(mode: DataSaverImageMode) = viewModelScope.launch { preferences.setDataSaverImageMode(mode) }
    fun setReaderFont(font: ReaderFont) = viewModelScope.launch { preferences.setReaderFont(font) }
    fun setReaderFontSize(sizeSp: Int) = viewModelScope.launch { preferences.setReaderFontSize(sizeSp) }
    fun setReaderWidth(width: ReaderWidthMode) = viewModelScope.launch { preferences.setReaderWidth(width) }
    fun setReaderTheme(theme: ReaderThemeMode) = viewModelScope.launch { preferences.setReaderTheme(theme) }

    fun copyToClipboard(text: String, notice: String = "copied") {
        _events.tryEmit(UiEvent.CopyText(text))
        showTicker(TickerTone.SUCCESS, notice)
    }

    fun openExternalUrlInAnotherBrowser(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "open in another browser")
        _events.tryEmit(UiEvent.OpenExternalIntent(chooser))
    }

    private fun persistNormalTabs() {
        val snapshot = _tabs.value.filter { !it.isPrivate }.mapIndexed { index, t ->
            TabEntity(
                id = t.id,
                url = t.url,
                title = t.title,
                isPrivate = false,
                isPinned = t.isPinned,
                groupName = t.groupName,
                sortOrder = index,
                lastActiveAt = t.lastActiveAt,
                thumbnailPath = t.thumbnailPath
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.tabDao().clearNormalTabs()
            if (snapshot.isNotEmpty()) db.tabDao().upsertTabs(snapshot)
        }
    }

    // --- WebViewCallbacks ---
    override fun onTabMetaChanged(
        tabId: String,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
        isLoading: Boolean,
        progress: Int
    ) {
        _tabs.update { list ->
            list.map {
                if (it.id == tabId) {
                    it.copy(
                        url = url.ifBlank { it.url },
                        title = title.ifBlank { it.title },
                        canGoBack = canGoBack,
                        canGoForward = canGoForward,
                        isLoading = isLoading,
                        progress = progress
                    )
                } else it
            }
        }
    }

    override fun onCertUpdated(tabId: String, cert: SslCertDetails?) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(certDetails = cert) else it }
        }
    }

    override fun onVisitRecorded(tabId: String, title: String, url: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.isPrivate) return
        viewModelScope.launch(Dispatchers.IO) {
            db.historyDao().insert(HistoryEntity(title = title.ifBlank { url }, url = url))
        }
        persistNormalTabs()
    }

    override fun onTrackerBlocked(tabId: String, blockedHost: String, requestUrl: String, estimatedBytes: Long) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(blockedCount = it.blockedCount + 1) else it }
        }
        _perTabBlockedRequests.update { map ->
            val current = map[tabId].orEmpty()
            val updated = (listOf(BlockedRequestEntry(host = blockedHost, url = requestUrl)) + current).take(60)
            map + (tabId to updated)
        }
        viewModelScope.launch(Dispatchers.IO) {
            updateDailyStat {
                it.copy(
                    trackersBlocked = it.trackersBlocked + 1L,
                    dataSavedBytesEstimate = it.dataSavedBytesEstimate + estimatedBytes
                )
            }
            val cleanHost = blockedHost.lowercase().removePrefix("www.")
            if (cleanHost.isNotBlank()) {
                val prev = db.blockedDomainDao().getByDomain(cleanHost)
                db.blockedDomainDao().upsert(
                    BlockedDomainEntity(
                        domain = cleanHost,
                        count = (prev?.count ?: 0L) + 1L,
                        lastBlockedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    override fun onPageLoadRecorded(tabId: String, url: String) {
        viewModelScope.launch(Dispatchers.IO) {
            updateDailyStat { it.copy(pagesLoaded = it.pagesLoaded + 1L) }
        }
    }

    override fun onSiteThemeColorDetected(tabId: String, hexColor: String?) {
        _siteThemeColors.update { map ->
            if (hexColor.isNullOrBlank()) map - tabId else map + (tabId to hexColor)
        }
    }

    override fun onLinkLongPressed(tabId: String, url: String, label: String) {
        _linkPeekTarget.value = LinkPeekTarget(url = url, sourceHost = label)
    }

    override fun onTabError(tabId: String, error: com.showden.hop.browser.TabErrorState?) {
        val mapped = when (error) {
            null -> null
            is com.showden.hop.browser.TabErrorState.NetworkError -> TabErrorState(
                isSslError = false,
                description = "${error.kind.name.lowercase()}: ${error.description.ifBlank { "error ${error.code}" }}",
                failingUrl = error.failingUrl
            )
            is com.showden.hop.browser.TabErrorState.SslWarning -> TabErrorState(
                isSslError = true,
                description = "${error.reason} (${error.host})",
                failingUrl = error.url
            )
            is com.showden.hop.browser.TabErrorState.HttpsOnlyWarning -> TabErrorState(
                isSslError = false,
                isHttpsOnlyWarning = true,
                description = "unencrypted http blocked on ${error.host}",
                failingUrl = error.url
            )
            is com.showden.hop.browser.TabErrorState.RendererCrash -> TabErrorState(
                isSslError = false,
                description = "web renderer stopped unexpectedly",
                failingUrl = error.url
            )
            com.showden.hop.browser.TabErrorState.WebViewUnavailable -> TabErrorState(
                isSslError = false,
                isWebViewUnavailable = true,
                description = "Android System WebView is updating or unavailable on this device",
                failingUrl = ""
            )
        }
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(errorState = mapped) else it }
        }
    }

    override fun onOpenNewTab(url: String, isPrivate: Boolean) {
        newTab(url = url, isPrivate = isPrivate, select = true)
    }

    override fun onShowFileChooser(
        callback: ValueCallback<Array<Uri>>,
        params: WebChromeClient.FileChooserParams
    ) {
        _events.tryEmit(UiEvent.LaunchFileChooser(callback, params))
    }

    override fun onEnterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        _fullscreenView.value = view to callback
    }

    override fun onExitFullscreen() {
        _fullscreenView.value?.second?.onCustomViewHidden()
        _fullscreenView.value = null
    }

    override fun onFindResult(tabId: String, activeMatchOrdinal: Int, numberOfMatches: Int) {
        if (tabId == focusedTab()?.id) {
            _findMatchState.value = activeMatchOrdinal to numberOfMatches
        }
    }

    override fun onScrollChanged(tabId: String, deltaY: Int, scrollY: Int) {
        if (tabId != focusedTab()?.id) return
        if (settings.value.focusMode) {
            _toolbarVisible.value = false
            return
        }
        if (!settings.value.autoHideToolbar) {
            _toolbarVisible.value = true
            return
        }
        if (scrollY <= 12) {
            _toolbarVisible.value = true
        } else if (deltaY > 18) {
            _toolbarVisible.value = false
        } else if (deltaY < -18) {
            _toolbarVisible.value = true
        }
    }

    override fun onRequestSitePermission(prompt: SitePermissionPrompt) {
        viewModelScope.launch {
            val saved = db.sitePermissionDao().getPermission(prompt.origin, prompt.permissionType)
            if (saved != null) {
                prompt.onDecision(saved.granted, false)
            } else {
                _pendingPermissionPrompt.value = prompt
            }
        }
    }

    override fun onConfirmExternalApp(prompt: ExternalAppPrompt) {
        _pendingExternalAppPrompt.value = prompt
    }

    override fun onThumbnailUpdated(tabId: String, path: String) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(thumbnailPath = path) else it }
        }
    }

    override fun onDownloadStarted(fileName: String) {
        showTicker(
            tone = TickerTone.INFO,
            text = "downloading $fileName",
            actionLabel = "queue",
            onAction = { openPanel(BrowserPanel.Downloads) }
        )
    }

    override fun onOpenExternalScheme(intent: Intent) {
        _events.tryEmit(UiEvent.OpenExternalIntent(intent))
    }

    override fun onCleared() {
        super.onCleared()
        ttsEngine?.stop()
        ttsEngine?.shutdown()
        _tabs.value.forEach { webViewPool.suspendTab(it.id, it.isPrivate) }
    }
}
