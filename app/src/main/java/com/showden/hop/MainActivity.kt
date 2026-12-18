package com.showden.hop

import android.Manifest
import android.app.PictureInPictureParams
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.Settings
import android.util.Rational
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.showden.hop.browser.SecurityHardening
import com.showden.hop.browser.SitePermissionPrompt
import com.showden.hop.data.prefs.BarPosition
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.domain.commands.BuiltInData
import com.showden.hop.domain.commands.CommandParser
import com.showden.hop.ui.BrowserPanel
import com.showden.hop.ui.BrowserTab
import com.showden.hop.ui.HopViewModel
import com.showden.hop.ui.SuggestionKind
import com.showden.hop.ui.UiEvent
import com.showden.hop.ui.components.BiometricLockScreen
import com.showden.hop.ui.components.BookmarksScreen
import com.showden.hop.ui.components.BootLineOverlay
import com.showden.hop.ui.components.BottomCommandBar
import com.showden.hop.ui.components.ClearDataDialog
import com.showden.hop.ui.components.CommandOverlay
import com.showden.hop.ui.components.DiagnosticsScreen
import com.showden.hop.ui.components.DownloadsScreen
import com.showden.hop.ui.components.ExternalAppConfirmDialog
import com.showden.hop.ui.components.GestureTutorialOverlay
import com.showden.hop.ui.components.HelpScreen
import com.showden.hop.ui.components.HistoryScreen
import com.showden.hop.ui.components.HopDivider
import com.showden.hop.ui.components.HopTextField
import com.showden.hop.ui.components.LicensesScreen
import com.showden.hop.ui.components.LinkPeekSheet
import com.showden.hop.ui.components.MenuSheet
import com.showden.hop.ui.components.MiniDock
import com.showden.hop.ui.components.QrScanScreen
import com.showden.hop.ui.components.QrShowScreen
import com.showden.hop.ui.components.QuickActionsSheet
import com.showden.hop.ui.components.ReaderModeScreen
import com.showden.hop.ui.components.ReadingListScreen
import com.showden.hop.ui.components.SettingsScreen
import com.showden.hop.ui.components.SitePermissionDialog
import com.showden.hop.ui.components.SiteShieldDialog
import com.showden.hop.ui.components.StartPage
import com.showden.hop.ui.components.StatsDetailScreen
import com.showden.hop.ui.components.TabErrorOverlay
import com.showden.hop.ui.components.TabHistoryScreen
import com.showden.hop.ui.components.TabOverviewScreen
import com.showden.hop.ui.components.ThemeStudioScreen
import com.showden.hop.ui.components.TickerHost
import com.showden.hop.ui.components.TickerTone
import com.showden.hop.ui.components.UserscriptsScreen
import com.showden.hop.ui.components.WallpaperCropDialog
import com.showden.hop.ui.components.WallpaperProcessor
import com.showden.hop.ui.icons.HopIcon
import com.showden.hop.ui.icons.HopIcons
import com.showden.hop.ui.theme.HopTheme
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import com.showden.hop.ui.theme.parseHexColorOrNull
import java.io.File

class MainActivity : FragmentActivity() {

    private val viewModel: HopViewModel by viewModels()
    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val cb = pendingFileCallback
        pendingFileCallback = null
        cb?.onReceiveValue(uris.toTypedArray())
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
            val siteThemeHex by viewModel.activeSiteThemeColorHex.collectAsStateWithLifecycle()
            val siteColor = remember(siteThemeHex) { parseHexColorOrNull(siteThemeHex) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> viewModel.setAppForeground(true)
                        Lifecycle.Event.ON_PAUSE -> viewModel.setAppForeground(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    viewModel.setAppForeground(false)
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(isUnlocked, settings.biometricLockEnabled) {
                if (!isUnlocked && settings.biometricLockEnabled) {
                    promptBiometricUnlock()
                }
            }

            HopTheme(
                themeId = settings.themeId,
                customAccentHex = settings.customAccentHex,
                fullCustomThemeSeed = settings.fullCustomThemeSeed,
                fullCustomThemeForceLight = if (settings.fullCustomThemeSeed.isNotBlank()) settings.fullCustomThemeLight else null,
                siteThemeColor = siteColor,
                cornerRadiusDp = settings.cornerRadiusDp,
                uiFont = settings.uiFontChoice,
                uiFontScale = settings.uiFontScale,
                density = settings.uiDensity,
                iconStrokeScale = settings.iconStrokeScale,
                animSpeed = settings.animSpeed
            ) {
                val activePalette = LocalHopPalette.current

                LaunchedEffect(activePalette.isLight, settings.immersiveMode, settings.focusMode) {
                    val barBg = Color.TRANSPARENT
                    enableEdgeToEdge(
                        statusBarStyle = if (activePalette.isLight) SystemBarStyle.light(barBg, barBg) else SystemBarStyle.dark(barBg),
                        navigationBarStyle = if (activePalette.isLight) SystemBarStyle.light(barBg, barBg) else SystemBarStyle.dark(barBg)
                    )
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    if (settings.immersiveMode || settings.focusMode) {
                        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        controller.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        controller.show(WindowInsetsCompat.Type.systemBars())
                    }
                }

                if (!isUnlocked) {
                    BiometricLockScreen(onUnlock = { promptBiometricUnlock() })
                } else {
                    HopBrowserApp(
                        viewModel = viewModel,
                        onLaunchFileChooser = { callback, params ->
                            pendingFileCallback?.onReceiveValue(null)
                            pendingFileCallback = callback
                            val types = params.acceptTypes?.filter { it.isNotBlank() }?.toTypedArray()
                                ?: arrayOf("*/*")
                            fileChooserLauncher.launch(types.ifEmpty { arrayOf("*/*") })
                        },
                        onRequestDefaultBrowser = { openDefaultBrowserSettings() },
                        onPrintPdf = { webView, title -> printWebViewToPdf(webView, title) },
                        onRequestToggleBiometric = { enable ->
                            if (!enable) {
                                viewModel.setBoolPref("biometric_lock", false)
                                viewModel.showTicker(TickerTone.INFO, "biometric lock off")
                            } else {
                                promptBiometricConfirmEnable()
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.fullscreenView.value != null) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            viewModel.performClearOnExit()
        }
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val panel = intent.getStringExtra("open_panel")
        if (panel == "downloads") {
            viewModel.openPanel(BrowserPanel.Downloads)
            return
        }
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val url = intent.dataString
                if (SecurityHardening.isIncomingUriSafe(url)) {
                    viewModel.newTab(url = url!!.trim(), isPrivate = false, select = true)
                }
            }
            Intent.ACTION_WEB_SEARCH -> {
                val query = intent.getStringExtra("query") ?: intent.getStringExtra(android.app.SearchManager.QUERY)
                if (!query.isNullOrBlank()) {
                    viewModel.newTab(url = BuiltInData.START_URL, isPrivate = false, select = true)
                    viewModel.submitCommand(query)
                }
            }
        }
    }

    private fun openDefaultBrowserSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_BROWSER) && !rm.isRoleHeld(RoleManager.ROLE_BROWSER)) {
                roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_BROWSER))
                return
            }
        }
        runCatching {
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }
    }

    private fun printWebViewToPdf(webView: WebView, title: String) {
        val pm = getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = title.ifBlank { "hop_page" }
        val adapter = webView.createPrintDocumentAdapter(jobName)
        pm.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun promptBiometricUnlock() {
        val bm = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (bm.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            viewModel.setUnlocked(true)
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.setUnlocked(true)
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock HOP")
            .setSubtitle("Verify identity to access browser")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    private fun promptBiometricConfirmEnable() {
        val bm = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (bm.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            viewModel.showTicker(TickerTone.WARNING, "no device biometric/pin enrolled")
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.setBoolPref("biometric_lock", true)
                    viewModel.showTicker(TickerTone.SUCCESS, "biometric lock enabled")
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Enable HOP Lock")
            .setSubtitle("Confirm device biometric or PIN")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HopBrowserApp(
    viewModel: HopViewModel,
    onLaunchFileChooser: (ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams) -> Unit,
    onRequestDefaultBrowser: () -> Unit,
    onPrintPdf: (WebView, String) -> Unit,
    onRequestToggleBiometric: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val palette = LocalHopPalette.current
    val density = LocalDensity.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val routeState by viewModel.routeState.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val lastTabSwitchDir by viewModel.lastTabSwitchDirection.collectAsStateWithLifecycle()
    val splitTab by viewModel.splitTab.collectAsStateWithLifecycle()
    val splitRatio by viewModel.splitRatio.collectAsStateWithLifecycle()
    val focusedSplitPane by viewModel.focusedSplitPane.collectAsStateWithLifecycle()
    val recentlyClosedTabs by viewModel.recentlyClosedTabs.collectAsStateWithLifecycle()
    val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()
    val todayStat by viewModel.todayStat.collectAsStateWithLifecycle()
    val recentDailyStats by viewModel.recentDailyStats.collectAsStateWithLifecycle()
    val topBlockedDomains by viewModel.topBlockedDomains.collectAsStateWithLifecycle()
    val perTabBlockedRequests by viewModel.perTabBlockedRequests.collectAsStateWithLifecycle()
    val dataSizes by viewModel.dataSizes.collectAsStateWithLifecycle()
    val currentTicker by viewModel.currentTicker.collectAsStateWithLifecycle()
    val linkPeekTarget by viewModel.linkPeekTarget.collectAsStateWithLifecycle()
    val showTutorialReplay by viewModel.showTutorialReplay.collectAsStateWithLifecycle()
    val settingsInitialCategory by viewModel.settingsInitialCategory.collectAsStateWithLifecycle()

    val ttsActive by viewModel.ttsActive.collectAsStateWithLifecycle()
    val ttsPaused by viewModel.ttsPaused.collectAsStateWithLifecycle()
    val ttsRate by viewModel.ttsRate.collectAsStateWithLifecycle()
    val ttsTitle by viewModel.ttsTitle.collectAsStateWithLifecycle()

    val activePanel by viewModel.activePanel.collectAsStateWithLifecycle()
    val isCommandFocused by viewModel.isCommandFocused.collectAsStateWithLifecycle()
    val commandInput by viewModel.commandInput.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val toolbarVisible by viewModel.toolbarVisible.collectAsStateWithLifecycle()
    val findBarVisible by viewModel.findBarVisible.collectAsStateWithLifecycle()
    val findQuery by viewModel.findQuery.collectAsStateWithLifecycle()
    val findMatchState by viewModel.findMatchState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val readingList by viewModel.readingList.collectAsStateWithLifecycle()
    val speedDials by viewModel.speedDials.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val searchEngines by viewModel.searchEngines.collectAsStateWithLifecycle()
    val userscripts by viewModel.userscripts.collectAsStateWithLifecycle()
    val sitePermissions by viewModel.sitePermissions.collectAsStateWithLifecycle()
    val siteRules by viewModel.siteRules.collectAsStateWithLifecycle()
    val diagnosticLogs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()
    val filterStats by viewModel.filterStats.collectAsStateWithLifecycle()
    val readerArticle by viewModel.readerArticle.collectAsStateWithLifecycle()
    val tabHistoryEntries by viewModel.tabHistoryEntries.collectAsStateWithLifecycle()
    val pendingPermissionPrompt by viewModel.pendingPermissionPrompt.collectAsStateWithLifecycle()
    val pendingExternalAppPrompt by viewModel.pendingExternalAppPrompt.collectAsStateWithLifecycle()
    val fullscreenView by viewModel.fullscreenView.collectAsStateWithLifecycle()

    var pendingExportText by remember { mutableStateOf<String?>(null) }
    var showBootLine by remember(settings.bootLineEnabled) { mutableStateOf(settings.bootLineEnabled) }
    var showWallpaperCropDialog by remember { mutableStateOf(false) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveWallpaperFromUri(uri) {
                showWallpaperCropDialog = true
            }
        }
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val txt = pendingExportText
        pendingExportText = null
        if (uri != null && txt != null) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(txt.toByteArray()) }
            viewModel.showTicker(TickerTone.SUCCESS, "bookmarks exported")
        }
    }

    val importHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            if (txt.isNotBlank()) viewModel.importBookmarksHtmlText(txt)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val txt = pendingExportText
        pendingExportText = null
        if (uri != null && txt != null) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(txt.toByteArray()) }
            viewModel.showTicker(TickerTone.SUCCESS, "backup saved")
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            if (txt.isNotBlank()) viewModel.importFullBackupJson(txt)
        }
    }

    var pendingAndroidPermPrompt by remember { mutableStateOf<SitePermissionPrompt?>(null) }
    val runtimePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val prompt = pendingAndroidPermPrompt
        pendingAndroidPermPrompt = null
        if (prompt != null) {
            val allGranted = results.values.all { it }
            viewModel.resolveSitePermission(prompt, allow = allGranted, remember = allGranted)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { ev ->
            when (ev) {
                is UiEvent.ShareUrl -> {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, ev.title)
                        putExtra(Intent.EXTRA_TEXT, ev.url)
                    }
                    context.startActivity(Intent.createChooser(share, "share url"))
                }
                is UiEvent.PrintPdf -> onPrintPdf(ev.webView, ev.title)
                is UiEvent.LaunchFileChooser -> onLaunchFileChooser(ev.callback, ev.params)
                is UiEvent.OpenExternalIntent -> runCatching { context.startActivity(ev.intent) }
                is UiEvent.CopyText -> clipboard.setText(AnnotatedString(ev.text))
            }
        }
    }

    val focusedTab = remember(activeTab, splitTab, focusedSplitPane) {
        if (splitTab != null && focusedSplitPane == 1) splitTab else activeTab
    }

    // Back button exits Focus Mode as well as overlays/WebView history
    BackHandler(
        enabled = fullscreenView != null ||
            isCommandFocused ||
            activePanel != BrowserPanel.None ||
            findBarVisible ||
            settings.focusMode ||
            (focusedTab?.canGoBack == true)
    ) {
        when {
            fullscreenView != null -> viewModel.onExitFullscreen()
            isCommandFocused -> viewModel.dismissCommandBar()
            activePanel != BrowserPanel.None -> viewModel.closePanel()
            findBarVisible -> viewModel.closeFindBar()
            settings.focusMode -> viewModel.toggleFocusMode()
            else -> viewModel.goBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val primaryTab = activeTab
        val secondaryTab = splitTab

        // Main Browser Viewport (Single Pane with tab slide animation OR Stacked Split View)
        if (secondaryTab != null && primaryTab != null) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                val totalHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(splitRatio.coerceIn(0.25f, 0.75f))
                            .border(
                                width = if (focusedSplitPane == 0) 1.5.dp else 0.dp,
                                color = if (focusedSplitPane == 0) palette.accent else palette.background
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { viewModel.focusSplitPane(0) }
                    ) {
                        TabContentPane(
                            tab = primaryTab,
                            viewModel = viewModel,
                            allTabs = tabs,
                            settings = settings,
                            routeState = routeState,
                            speedDials = speedDials,
                            history = history,
                            todayStat = todayStat,
                            recentDailyStats = recentDailyStats,
                            panelOpen = activePanel != BrowserPanel.None
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(palette.surfaceElevated)
                            .pointerInput(totalHeightPx) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    viewModel.setSplitRatio(splitRatio + (dragAmount / totalHeightPx))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(3.dp)
                                .background(palette.accent)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight((1f - splitRatio).coerceIn(0.25f, 0.75f))
                            .border(
                                width = if (focusedSplitPane == 1) 1.5.dp else 0.dp,
                                color = if (focusedSplitPane == 1) palette.accent else palette.background
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { viewModel.focusSplitPane(1) }
                    ) {
                        TabContentPane(
                            tab = secondaryTab,
                            viewModel = viewModel,
                            allTabs = tabs,
                            settings = settings,
                            routeState = routeState,
                            speedDials = speedDials,
                            history = history,
                            todayStat = todayStat,
                            recentDailyStats = recentDailyStats,
                            panelOpen = activePanel != BrowserPanel.None
                        )
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = primaryTab?.id,
                transitionSpec = {
                    val dur = palette.animDurationMs
                    if (dur == 0 || lastTabSwitchDir == 0) {
                        fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                    } else {
                        val dir = lastTabSwitchDir
                        (slideInHorizontally(tween(dur)) { it * dir } + fadeIn(tween(dur))) togetherWith
                            (slideOutHorizontally(tween(dur)) { -it * dir } + fadeOut(tween(dur)))
                    }
                },
                label = "tab_viewport_slide"
            ) { renderedTabId ->
                val tabToRender = tabs.firstOrNull { it.id == renderedTabId } ?: primaryTab
                TabContentPane(
                    tab = tabToRender,
                    viewModel = viewModel,
                    allTabs = tabs,
                    settings = settings,
                    routeState = routeState,
                    speedDials = speedDials,
                    history = history,
                    todayStat = todayStat,
                    recentDailyStats = recentDailyStats,
                    panelOpen = activePanel != BrowserPanel.None
                )
            }
        }

        // Single Command Bar + Optional Mini Dock / Find Bar (Top or Bottom)
        if (!isCommandFocused && activePanel == BrowserPanel.None && fullscreenView == null) {
            val activeDownload = remember(downloads) {
                downloads.firstOrNull { it.status == "RUNNING" || it.status == "QUEUED" || it.status == "PAUSED" }
            }
            val isTop = settings.barPosition == BarPosition.TOP
            val barAlignment = if (isTop) Alignment.TopCenter else Alignment.BottomCenter
            val showCommandBar = toolbarVisible && !settings.immersiveMode && !settings.focusMode
            val isCurrentBookmarked = remember(bookmarks, focusedTab?.url) {
                val u = focusedTab?.url
                !u.isNullOrBlank() && u != BuiltInData.START_URL && bookmarks.any { it.url == u }
            }

            Column(modifier = Modifier.align(barAlignment).fillMaxWidth()) {
                val dockAndFind = @Composable {
                    if (findBarVisible) {
                        FindInPageBar(
                            query = findQuery,
                            matches = findMatchState,
                            onQueryChange = { viewModel.updateFindQuery(it) },
                            onFindNext = { viewModel.findNext(it) },
                            onClose = { viewModel.closeFindBar() }
                        )
                    }
                    MiniDock(
                        activeDownload = activeDownload,
                        ttsActive = ttsActive,
                        ttsPaused = ttsPaused,
                        ttsTitle = ttsTitle,
                        splitActive = secondaryTab != null,
                        onPauseDownload = { viewModel.downloadEngine.pause(it) },
                        onResumeDownload = { id ->
                            val ua = focusedTab?.let { viewModel.webViewPool.getExistingWebView(it.id)?.settings?.userAgentString }.orEmpty()
                            viewModel.downloadEngine.resume(id, ua)
                        },
                        onOpenDownloads = { viewModel.openPanel(BrowserPanel.Downloads) },
                        onToggleTtsPause = { viewModel.pauseOrResumeTts() },
                        onStopTts = { viewModel.stopTts() },
                        onSwapSplit = { viewModel.swapSplitPanes() },
                        onCloseSplit = { viewModel.closeSplitView() }
                    )
                }

                if (!isTop) dockAndFind()

                BottomCommandBar(
                    tabs = tabs,
                    focusedTab = focusedTab,
                    activeTabId = activeTab?.id,
                    settings = settings,
                    routeState = routeState,
                    isBookmarked = isCurrentBookmarked,
                    isSplitMode = secondaryTab != null,
                    isTop = isTop,
                    visible = showCommandBar,
                    onBack = { viewModel.goBack() },
                    onLongPressBack = { viewModel.runGestureAction(settings.gestureLongPressBack) },
                    onFocusCommand = { viewModel.focusCommandBar() },
                    onNavigateUrl = { url ->
                        val targetId = focusedTab?.id ?: viewModel.newTab(url, false)
                        viewModel.navigateTab(targetId, url)
                    },
                    onReload = { viewModel.reloadOrStop() },
                    onToggleBookmark = { viewModel.toggleBookmarkCurrent() },
                    onOpenTabs = { viewModel.openPanel(BrowserPanel.Tabs) },
                    onSelectTab = { viewModel.selectTab(it) },
                    onOpenMenu = { viewModel.openPanel(BrowserPanel.Menu) },
                    onOpenShield = { viewModel.openPanel(BrowserPanel.SiteShield) },
                    onOpenRoute = { viewModel.openSettings("route") },
                    onOpenTrail = { viewModel.openTabHistory() },
                    onShowQr = { viewModel.openPanel(BrowserPanel.QrShow) },
                    onScanQr = { viewModel.openPanel(BrowserPanel.QrScan) },
                    onCopyUrl = {
                        focusedTab?.url?.let { viewModel.copyToClipboard(it, "url copied") }
                    },
                    onShareUrl = {
                        focusedTab?.url?.takeIf { it != BuiltInData.START_URL }?.let { url ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, url)
                            }
                            context.startActivity(Intent.createChooser(share, "share url"))
                        }
                    },
                    onPasteAndGo = {
                        val clip = clipboard.getText()?.text.orEmpty().trim()
                        if (clip.isNotBlank()) viewModel.submitCommand(clip)
                    },
                    onSwipeBarLeft = {
                        if (settings.swipeBarToSwitchTabs) viewModel.switchTabRelative(1)
                    },
                    onSwipeBarRight = {
                        if (settings.swipeBarToSwitchTabs) viewModel.switchTabRelative(-1)
                    },
                    onToggleMute = { focusedTab?.id?.let { viewModel.toggleTabMuted(it) } }
                )

                if (isTop) dockAndFind()
            }
        }

        // Single small handle to exit Focus Mode
        if (settings.focusMode && activePanel == BrowserPanel.None && !isCommandFocused && fullscreenView == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(palette.cornerRadius))
                    .background(palette.surface.copy(alpha = 0.88f))
                    .border(1.dp, palette.divider, RoundedCornerShape(palette.cornerRadius))
                    .clickable { viewModel.toggleFocusMode() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("exit_focus_handle")
            ) {
                Text(
                    text = "exit focus",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.accent
                )
            }
        }

        // Focused Command Line Overlay
        if (isCommandFocused) {
            CommandOverlay(
                query = commandInput,
                suggestions = suggestions,
                isPrivate = focusedTab?.isPrivate == true,
                onQueryChange = { viewModel.onCommandInputChange(it) },
                onSubmit = { viewModel.submitCommand(it) },
                onSelectSuggestion = { item ->
                    when (item.kind) {
                        SuggestionKind.OPEN_TAB -> {
                            viewModel.dismissCommandBar()
                            item.tabId?.let { viewModel.selectTab(it) } ?: viewModel.submitCommand(item.insertText)
                        }
                        SuggestionKind.BANG -> viewModel.onCommandInputChange(item.insertText)
                        SuggestionKind.COMMAND -> {
                            if (item.insertText == ":find" || item.insertText == ":theme") {
                                viewModel.onCommandInputChange("${item.insertText} ")
                            } else {
                                viewModel.submitCommand(item.insertText)
                            }
                        }
                        else -> viewModel.submitCommand(item.insertText)
                    }
                },
                onScanQr = { viewModel.openPanel(BrowserPanel.QrScan) },
                onDismiss = { viewModel.dismissCommandBar() }
            )
        }

        // Panels & Sheets
        when (activePanel) {
            BrowserPanel.None -> Unit
            BrowserPanel.Menu -> {
                MenuSheet(
                    focusedTab = focusedTab,
                    isSplitMode = secondaryTab != null,
                    isFocusMode = settings.focusMode,
                    isDesktopMode = focusedTab?.desktopMode == true,
                    isForceDark = focusedTab?.forceDark == true,
                    isReaderMode = false,
                    hasPrivateTabs = tabs.any { it.isPrivate },
                    routeState = routeState,
                    onNewTab = { viewModel.newTab(BuiltInData.START_URL, false) },
                    onNewPrivateTab = { viewModel.newTab(BuiltInData.START_URL, true) },
                    onToggleSplit = { viewModel.toggleSplitView() },
                    onToggleFocus = { viewModel.toggleFocusMode() },
                    onToggleReader = { viewModel.toggleReaderMode() },
                    onToggleDesktop = { viewModel.toggleDesktopMode() },
                    onToggleForceDark = { viewModel.toggleForceDarkMode() },
                    onToggleMute = { focusedTab?.id?.let { viewModel.toggleTabMuted(it) } },
                    onPanicShred = { viewModel.panicShredPrivateSession() },
                    onFindInPage = { viewModel.openFindBar() },
                    onOpenBookmarks = { viewModel.openPanel(BrowserPanel.Bookmarks) },
                    onOpenHistory = { viewModel.openPanel(BrowserPanel.History) },
                    onOpenReadingList = { viewModel.openPanel(BrowserPanel.ReadingList) },
                    onOpenDownloads = { viewModel.openPanel(BrowserPanel.Downloads) },
                    onOpenUserscripts = { viewModel.openPanel(BrowserPanel.Userscripts) },
                    onOpenThemeStudio = { viewModel.openPanel(BrowserPanel.ThemeStudio) },
                    onOpenRoute = { viewModel.openSettings("route") },
                    onOpenStats = { viewModel.openPanel(BrowserPanel.Stats) },
                    onOpenTrail = { viewModel.openTabHistory() },
                    onSaveOffline = { viewModel.saveCurrentPageOffline() },
                    onShare = {
                        focusedTab?.url?.let { url ->
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, url)
                            }
                            context.startActivity(Intent.createChooser(share, "share url"))
                        }
                    },
                    onShowQr = { viewModel.openPanel(BrowserPanel.QrShow) },
                    onScanQr = { viewModel.openPanel(BrowserPanel.QrScan) },
                    onSavePdf = {
                        val wv = focusedTab?.let { viewModel.webViewPool.getExistingWebView(it.id) }
                        if (wv != null) onPrintPdf(wv, focusedTab.title)
                    },
                    onTranslate = { viewModel.translateCurrentPage() },
                    onOpenExternal = {
                        focusedTab?.url?.let { viewModel.openExternalUrlInAnotherBrowser(it) }
                    },
                    onOpenShield = { viewModel.openPanel(BrowserPanel.SiteShield) },
                    onOpenSettings = { viewModel.openSettings(null) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Tabs -> {
                TabOverviewScreen(
                    tabs = tabs,
                    activeTabId = activeTab?.id,
                    recentlyClosed = recentlyClosedTabs,
                    viewMode = settings.tabViewMode,
                    onChangeViewMode = { viewModel.setTabViewMode(it) },
                    onSelectTab = { viewModel.selectTab(it) },
                    onCloseTab = { viewModel.closeTab(it) },
                    onNewTab = { priv -> viewModel.newTab(BuiltInData.START_URL, priv) },
                    onRestoreClosed = { viewModel.restoreClosedTab() },
                    onTogglePin = { viewModel.togglePinTab(it) },
                    onDuplicateTab = { viewModel.duplicateTab(it) },
                    onSetGroup = { id, g -> viewModel.setTabGroup(id, g) },
                    onMoveTab = { id, d -> viewModel.moveTab(id, d) },
                    onCloseMultipleTabs = { ids -> viewModel.closeTabs(ids.toSet()) },
                    onGroupMultipleTabs = { ids, g -> viewModel.setGroupForTabs(ids.toSet(), g) },
                    onCloseAllPrivateTabs = { viewModel.closeAllPrivateTabs() },
                    onPanicShredPrivate = { viewModel.panicShredPrivateSession() },
                    onCloseAllTabs = { viewModel.closeAllTabs() },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.ThemeStudio -> {
                ThemeStudioScreen(
                    settings = settings,
                    customThemes = customThemes,
                    onSelectPresetTheme = { viewModel.setTheme(it) },
                    onSetCustomAccent = { viewModel.setCustomAccent(it) },
                    onApplyFullCustomSeed = { hex, light -> viewModel.applyFullCustomTheme(hex, light) },
                    onSaveNamedCustomTheme = { n, hex, light -> viewModel.saveCustomTheme(n, hex, light) },
                    onDeleteCustomTheme = { viewModel.deleteCustomTheme(it) },
                    onSetInt = { k, v -> viewModel.setIntPref(k, v) },
                    onSetFloat = { k, v -> viewModel.setFloatPref(k, v) },
                    onSetString = { k, v -> viewModel.setStringPref(k, v) },
                    onPickWallpaper = {
                        wallpaperPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onOpenWallpaperCrop = { showWallpaperCropDialog = true },
                    onClearWallpaper = { viewModel.clearWallpaper() },
                    onExtractWallpaperAccent = { viewModel.applyWallpaperPalette() },
                    onResetDefaults = { viewModel.resetThemeDefaults() },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Stats -> {
                StatsDetailScreen(
                    todayStat = todayStat,
                    allDailyStats = recentDailyStats,
                    topBlockedDomains = topBlockedDomains,
                    totalBlockedLifetime = settings.trackersBlockedTotal,
                    totalDataSavedLifetime = settings.dataSavedBytes,
                    onResetStats = { viewModel.resetStats() },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.QuickActions -> {
                QuickActionsSheet(
                    orderCsv = settings.quickActionsOrder,
                    onUpdateOrder = { viewModel.setStringPref("quick_actions", it) },
                    onRunAction = { viewModel.runQuickAction(it) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Bookmarks -> {
                BookmarksScreen(
                    bookmarks = bookmarks,
                    currentUrl = focusedTab?.url,
                    currentTitle = focusedTab?.title,
                    onOpenUrl = { url ->
                        val id = focusedTab?.id ?: viewModel.newTab(url, false)
                        viewModel.navigateTab(id, url)
                    },
                    onAddBookmark = { title, url, folder -> viewModel.addOrUpdateBookmark(title, url, folder) },
                    onUpdateBookmark = { viewModel.updateBookmark(it) },
                    onDeleteBookmark = { viewModel.deleteBookmark(it) },
                    onDeleteSelected = { viewModel.deleteBookmarksByIds(it) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.History -> {
                HistoryScreen(
                    history = history,
                    onOpenUrl = { url ->
                        val id = focusedTab?.id ?: viewModel.newTab(url, false)
                        viewModel.navigateTab(id, url)
                    },
                    onDeleteItem = { viewModel.deleteHistoryItem(it) },
                    onDeleteSelected = { viewModel.deleteHistoryByIds(it) },
                    onClearAll = { viewModel.clearHistoryAll() },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.ReadingList -> {
                ReadingListScreen(
                    items = readingList,
                    onOpenOfflineArticle = { viewModel.openOfflineArticle(it) },
                    onToggleRead = { id, r -> viewModel.toggleReadingListRead(id, r) },
                    onUpdateItem = { viewModel.updateReadingListItem(it) },
                    onDeleteItem = { viewModel.deleteReadingListById(it) },
                    onDeleteSelected = { viewModel.deleteReadingListByIds(it) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Downloads -> {
                DownloadsScreen(
                    downloads = downloads,
                    onPause = { viewModel.downloadEngine.pause(it) },
                    onResume = { id ->
                        val ua = focusedTab?.let { viewModel.webViewPool.getExistingWebView(it.id)?.settings?.userAgentString }.orEmpty()
                        viewModel.downloadEngine.resume(id, ua)
                    },
                    onRetry = { id ->
                        val ua = focusedTab?.let { viewModel.webViewPool.getExistingWebView(it.id)?.settings?.userAgentString }.orEmpty()
                        viewModel.downloadEngine.retry(id, ua)
                    },
                    onOpen = { item ->
                        runCatching { context.startActivity(viewModel.downloadEngine.openDownloadIntent(item)) }
                            .onFailure { viewModel.showTicker(TickerTone.WARNING, "no app to open file") }
                    },
                    onShare = { item ->
                        runCatching {
                            context.startActivity(Intent.createChooser(viewModel.downloadEngine.shareDownloadIntent(item), "share file"))
                        }
                    },
                    onDelete = { viewModel.downloadEngine.delete(it) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Settings -> {
                SettingsScreen(
                    settings = settings,
                    engines = searchEngines,
                    filterStats = filterStats,
                    sitePermissions = sitePermissions,
                    routeState = routeState,
                    initialCategory = settingsInitialCategory,
                    onSelectSearchEngine = { viewModel.setDefaultEngine(it) },
                    onAddCustomEngine = { n, b, t -> viewModel.addCustomSearchEngine(n, b, t) },
                    onDeleteCustomEngine = { viewModel.deleteCustomSearchEngine(it) },
                    onSelectTheme = { viewModel.setTheme(it) },
                    onSetBoolean = { k, v -> viewModel.setBoolPref(k, v) },
                    onSetInt = { k, v -> viewModel.setIntPref(k, v) },
                    onSetString = { k, v -> viewModel.setStringPref(k, v) },
                    onSetDataSaverImages = { viewModel.setDataSaverImageMode(it) },
                    onApplyRoute = { mode, dns, bridge, custom -> viewModel.applyRoute(mode, dns, bridge, custom) },
                    onNewTorIdentity = { viewModel.requestNewTorIdentity() },
                    onUpdateFiltersNow = { viewModel.updateFilterListsNow() },
                    onRevokePermission = { o, t -> viewModel.deleteSitePermission(o, t) },
                    onToggleBiometricLock = onRequestToggleBiometric,
                    onOpenClearData = { viewModel.openPanel(BrowserPanel.ClearData) },
                    onOpenThemeStudio = { viewModel.openPanel(BrowserPanel.ThemeStudio) },
                    onOpenStats = { viewModel.openPanel(BrowserPanel.Stats) },
                    onOpenUserscripts = { viewModel.openPanel(BrowserPanel.Userscripts) },
                    onExportBookmarksHtml = {
                        viewModel.exportBookmarksHtmlText { html ->
                            pendingExportText = html
                            exportHtmlLauncher.launch("hop_bookmarks.html")
                        }
                    },
                    onImportBookmarksHtml = { importHtmlLauncher.launch(arrayOf("text/html", "text/plain")) },
                    onExportFullJson = {
                        viewModel.exportFullBackupJson { json ->
                            pendingExportText = json
                            exportJsonLauncher.launch("hop_backup.json")
                        }
                    },
                    onImportFullJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    onReplayTutorial = {
                        viewModel.closePanel()
                        viewModel.triggerTutorialReplay(true)
                    },
                    onOpenHelp = { viewModel.openPanel(BrowserPanel.Help) },
                    onOpenDiagnostics = { viewModel.openPanel(BrowserPanel.Diagnostics) },
                    onOpenLicenses = { viewModel.openPanel(BrowserPanel.Licenses) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Userscripts -> {
                UserscriptsScreen(
                    scripts = userscripts,
                    onToggle = { id, en -> viewModel.toggleUserscript(id, en) },
                    onSave = { viewModel.saveUserscript(it) },
                    onDelete = { viewModel.deleteUserscript(it) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.QrShow -> {
                val qrUrl = focusedTab?.url?.takeIf { it != BuiltInData.START_URL } ?: "https://hopbrowser.local"
                QrShowScreen(
                    url = qrUrl,
                    title = focusedTab?.title.orEmpty(),
                    onShareUrl = { txt ->
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, txt)
                        }
                        context.startActivity(Intent.createChooser(share, "share"))
                    },
                    onSavedPngNotice = { msg -> viewModel.showTicker(TickerTone.INFO, msg) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.QrScan -> {
                QrScanScreen(
                    onResult = { scanned ->
                        viewModel.closePanel()
                        viewModel.submitCommand(scanned)
                    },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Diagnostics -> {
                DiagnosticsScreen(
                    logs = diagnosticLogs,
                    filterStats = filterStats,
                    onClearLogs = { viewModel.clearDiagnosticLogs() },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Licenses -> {
                LicensesScreen(onDismiss = { viewModel.closePanel() })
            }
            BrowserPanel.Help -> {
                HelpScreen(
                    onRunCommand = {
                        viewModel.closePanel()
                        viewModel.submitCommand(it)
                    },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.Reader -> {
                val art = readerArticle
                if (art != null) {
                    ReaderModeScreen(
                        article = art,
                        settings = settings,
                        ttsActive = ttsActive,
                        ttsPaused = ttsPaused,
                        ttsRate = ttsRate,
                        onToggleTts = { viewModel.toggleTtsForCurrentArticle() },
                        onCycleTtsRate = { viewModel.cycleTtsRate() },
                        onSetFont = { viewModel.setReaderFont(it) },
                        onSetFontSize = { viewModel.setReaderFontSize(it) },
                        onSetWidth = { viewModel.setReaderWidth(it) },
                        onSetTheme = { viewModel.setReaderTheme(it) },
                        onSaveOffline = { viewModel.saveCurrentPageOffline() },
                        onDismiss = { viewModel.closePanel() }
                    )
                } else {
                    LaunchedEffect(Unit) { viewModel.closePanel() }
                }
            }
            BrowserPanel.TabHistory -> {
                TabHistoryScreen(
                    entries = tabHistoryEntries,
                    onJumpToIndex = { viewModel.jumpToTabHistoryIndex(it) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.ClearData -> {
                ClearDataDialog(
                    sizes = dataSizes,
                    historyCount = history.size,
                    downloadsCount = downloads.size,
                    onConfirm = { h, cache, cookies, storage, dl, form, hrs ->
                        viewModel.clearBrowsingData(h, cache, cookies, storage, dl, form, hrs)
                        viewModel.closePanel()
                    },
                    onDismiss = { viewModel.closePanel() }
                )
            }
            BrowserPanel.SiteShield -> {
                val host = CommandParser.extractHost(focusedTab?.url).removePrefix("www.")
                val allowlisted = siteRules.firstOrNull { it.host == host }?.adBlockAllowlisted == true
                val blockedReqs = focusedTab?.let { perTabBlockedRequests[it.id] }.orEmpty()
                SiteShieldDialog(
                    host = host,
                    isHttps = focusedTab?.url?.startsWith("https://") == true,
                    blockedCount = focusedTab?.blockedCount ?: 0,
                    blockedRequests = blockedReqs,
                    isAllowlisted = allowlisted,
                    certDetails = focusedTab?.certDetails,
                    isMuted = focusedTab?.isMuted == true,
                    onToggleMute = { focusedTab?.id?.let { viewModel.toggleTabMuted(it) } },
                    onToggleAllowlist = { viewModel.toggleSiteAllowlist(host) },
                    onReportBrokenPage = { viewModel.reportBrokenPage(host) },
                    onDismiss = { viewModel.closePanel() }
                )
            }
        }

        // Wallpaper Crop, Dim & Cached Blur Modal
        if (showWallpaperCropDialog) {
            val rawPath = remember {
                val raw = File(context.filesDir, WallpaperProcessor.RAW_FILE)
                if (raw.exists()) raw.absolutePath else settings.wallpaperPath
            }
            WallpaperCropDialog(
                rawImagePath = rawPath,
                initialDim = settings.wallpaperDim,
                initialBlur = settings.wallpaperBlur,
                initialCropScale = settings.wallpaperCropScale,
                initialOffsetX = settings.wallpaperCropOffsetX,
                initialOffsetY = settings.wallpaperCropOffsetY,
                onDismiss = { showWallpaperCropDialog = false },
                onApply = { dim, blur, scale, offX, offY ->
                    viewModel.applyWallpaperCropAndBlur(dim, blur, scale, offX, offY)
                },
                onClear = { viewModel.clearWallpaper() }
            )
        }

        // Link Peek Half-Sheet
        linkPeekTarget?.let { peek ->
            LinkPeekSheet(
                target = peek,
                onOpenHere = { url -> viewModel.openLinkPeekHere(url) },
                onOpenBackground = { url -> viewModel.openLinkPeekBackground(url) },
                onOpenSplit = { url -> viewModel.openUrlInSplit(url) },
                onCopy = { url -> viewModel.copyToClipboard(url, "link copied") },
                onShare = { url ->
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, url)
                    }
                    context.startActivity(Intent.createChooser(share, "share link"))
                },
                onDismiss = { viewModel.dismissLinkPeek() }
            )
        }

        // Fullscreen Video Container
        fullscreenView?.let { (view, _) ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color.Black)
            ) {
                AndroidView(
                    factory = {
                        (view.parent as? ViewGroup)?.removeView(view)
                        view
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Queued Non-Stacking Ticker Host
        TickerHost(
            currentMessage = currentTicker,
            position = settings.tickerPosition,
            commandBarPosition = settings.barPosition,
            isCommandFocused = isCommandFocused,
            onDismissCurrent = { viewModel.dismissTicker(it) },
            modifier = Modifier.align(
                if (settings.tickerPosition == BarPosition.BOTTOM && !isCommandFocused) Alignment.BottomCenter
                else Alignment.TopCenter
            )
        )

        // Non-blocking Cold Start Boot Line (<550ms)
        if (showBootLine) {
            BootLineOverlay(
                visible = showBootLine,
                onFinished = { showBootLine = false },
                modifier = Modifier.align(Alignment.TopStart)
            )
        }

        // First-Run / Replayable Gesture Tutorial
        if ((!settings.tutorialCompleted || showTutorialReplay) &&
            activePanel == BrowserPanel.None &&
            !isCommandFocused &&
            fullscreenView == null
        ) {
            GestureTutorialOverlay(onFinish = { viewModel.completeTutorial() })
        }

        // Site permission prompt dialog
        pendingPermissionPrompt?.let { prompt ->
            SitePermissionDialog(
                prompt = prompt,
                onResolve = { allow, rememberChoice ->
                    if (!allow) {
                        viewModel.resolveSitePermission(prompt, allow = false, remember = rememberChoice)
                    } else {
                        val androidPerms = when (prompt.permissionType) {
                            "CAMERA" -> arrayOf(Manifest.permission.CAMERA)
                            "MICROPHONE" -> arrayOf(Manifest.permission.RECORD_AUDIO)
                            "LOCATION" -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            else -> emptyArray()
                        }
                        val missing = androidPerms.filter {
                            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                        }
                        if (missing.isEmpty()) {
                            viewModel.resolveSitePermission(prompt, allow = true, remember = rememberChoice)
                        } else {
                            pendingAndroidPermPrompt = prompt
                            runtimePermLauncher.launch(missing.toTypedArray())
                        }
                    }
                }
            )
        }

        // External app confirmation prompt
        pendingExternalAppPrompt?.let { extPrompt ->
            ExternalAppConfirmDialog(
                prompt = extPrompt,
                onAllow = { viewModel.resolveExternalAppPrompt(allow = true, loadFallback = false) },
                onFallback = { viewModel.resolveExternalAppPrompt(allow = false, loadFallback = true) },
                onDeny = { viewModel.resolveExternalAppPrompt(allow = false, loadFallback = false) }
            )
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    matches: Pair<Int, Int>,
    onQueryChange: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalHopPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceElevated)
    ) {
        HopDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HopTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "find in page...",
                modifier = Modifier.weight(1f),
                trailing = if (query.isNotEmpty()) {
                    {
                        val label = if (matches.second > 0) "${matches.first + 1}/${matches.second}" else "0/0"
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.muted
                        )
                    }
                } else null
            )
            IconButton(onClick = { onFindNext(false) }, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                HopIcon(HopIcons.ChevronUp, contentDescription = "Previous match", tint = palette.onSurface, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { onFindNext(true) }, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                HopIcon(HopIcons.ChevronDown, contentDescription = "Next match", tint = palette.onSurface, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.minimumInteractiveComponentSize().size(36.dp)) {
                HopIcon(HopIcons.Close, contentDescription = "Close find", tint = palette.muted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TabContentPane(
    tab: BrowserTab?,
    viewModel: HopViewModel,
    allTabs: List<BrowserTab>,
    settings: com.showden.hop.data.prefs.HopSettings,
    routeState: com.showden.hop.route.RouteState,
    speedDials: List<com.showden.hop.data.db.SpeedDialEntity>,
    history: List<com.showden.hop.data.db.HistoryEntity>,
    todayStat: com.showden.hop.data.db.DailyStatEntity,
    recentDailyStats: List<com.showden.hop.data.db.DailyStatEntity>,
    panelOpen: Boolean
) {
    val palette = LocalHopPalette.current

    if (tab == null || tab.url == BuiltInData.START_URL) {
        StartPage(
            isPrivate = tab?.isPrivate == true,
            isMultiProfileSupported = viewModel.webViewPool.isMultiProfileSupported,
            settings = settings,
            speedDials = speedDials,
            recentTabs = allTabs,
            recentHistory = history,
            todayStat = todayStat,
            recentDailyStats = recentDailyStats,
            panelOpen = panelOpen,
            onFocusCommand = { viewModel.focusCommandBar("") },
            onOpenUrl = { url ->
                val targetId = tab?.id ?: viewModel.newTab(url, false)
                viewModel.navigateTab(targetId, url)
            },
            onSelectTab = { viewModel.selectTab(it) },
            onSaveSpeedDialFull = { id, title, url, folder, iconType, iconVal, iconCol, bgCol, pos ->
                viewModel.saveSpeedDialFull(id, title, url, folder, iconType, iconVal, iconCol, bgCol, pos)
            },
            onReorderSpeedDials = { viewModel.reorderSpeedDials(it) },
            onDeleteSpeedDial = { viewModel.deleteSpeedDial(it) },
            onUpdateBlockOrder = { csv -> viewModel.setStringPref("start_block_order", csv) },
            onSaveUserName = { name, prompted -> viewModel.saveUserName(name, prompted) },
            onOpenStatsDetail = { viewModel.openPanel(BrowserPanel.Stats) },
            routeState = routeState,
            onOpenSecurity = { viewModel.openSettings("privacy") },
            onOpenRoute = { viewModel.openSettings("route") }
        )
        return
    }

    var isRefreshing by remember(tab.id) { mutableStateOf(false) }
    LaunchedEffect(tab.isLoading) {
        if (!tab.isLoading) isRefreshing = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                if (settings.pullToRefreshEnabled) {
                    isRefreshing = true
                    viewModel.webViewPool.reload(tab.id)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            val bgArgb = palette.background.toArgb()
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(bgArgb)
                    }
                },
                update = { container ->
                    container.setBackgroundColor(bgArgb)
                    val wv = viewModel.webViewPool.getOrCreateWebView(
                        tabId = tab.id,
                        initialUrl = tab.url,
                        isPrivate = tab.isPrivate
                    )
                    if (wv != null && container.getChildAt(0) !== wv) {
                        container.removeAllViews()
                        (wv.parent as? ViewGroup)?.removeView(wv)
                        container.addView(
                            wv,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        tab.errorState?.let { err ->
            TabErrorOverlay(
                error = err,
                onReload = { viewModel.webViewPool.reload(tab.id) },
                onGoBack = {
                    viewModel.onTabError(tab.id, null)
                    if (!viewModel.webViewPool.goBack(tab.id)) {
                        viewModel.navigateTab(tab.id, BuiltInData.START_URL)
                    }
                },
                onRetryWithSecureDns = { viewModel.retryTabWithRoute(tab.id, RouteMode.SECURE_DNS) },
                onRetryWithTor = { viewModel.retryTabWithRoute(tab.id, RouteMode.TOR) },
                onOpenExternal = { viewModel.openExternalUrlInAnotherBrowser(it) },
                onProceedHttpOnce = {
                    val host = CommandParser.extractHost(err.failingUrl)
                    viewModel.proceedHttpOnce(tab.id, host, err.failingUrl)
                }
            )
        }
    }
}
