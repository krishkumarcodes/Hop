package com.showden.hop.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.showden.hop.ui.theme.AnimSpeed
import com.showden.hop.ui.theme.AppFontChoice
import com.showden.hop.ui.theme.HopThemeId
import com.showden.hop.ui.theme.UiDensity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hopDataStore: DataStore<Preferences> by preferencesDataStore(name = "hop_prefs")

enum class DataSaverImageMode(val id: String, val label: String) {
    NORMAL("normal", "load all"),
    TAP_TO_LOAD("tap", "tap to load"),
    BLOCK("block", "block images");

    companion object {
        fun fromId(id: String?): DataSaverImageMode = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class ReaderFont(val id: String, val label: String) {
    SERIF("serif", "lora serif"),
    SANS("sans", "space grotesk"),
    MONO("mono", "jetbrains mono");

    companion object {
        fun fromId(id: String?): ReaderFont = entries.firstOrNull { it.id == id } ?: SERIF
    }
}

enum class ReaderThemeMode(val id: String, val label: String) {
    APP("app", "follow app"),
    PAPER("paper", "warm paper"),
    INK("ink", "ink dark"),
    AMOLED("amoled", "amoled black");

    companion object {
        fun fromId(id: String?): ReaderThemeMode = entries.firstOrNull { it.id == id } ?: APP
    }
}

enum class ReaderWidthMode(val id: String, val label: String, val maxWidthDp: Int) {
    NARROW("narrow", "narrow", 520),
    MEDIUM("medium", "medium", 640),
    WIDE("wide", "wide", 780);

    companion object {
        fun fromId(id: String?): ReaderWidthMode = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class BarPosition(val id: String, val label: String) {
    BOTTOM("bottom", "bottom"),
    TOP("top", "top");

    companion object {
        fun fromId(id: String?): BarPosition = entries.firstOrNull { it.id == id } ?: BOTTOM
    }
}

enum class TabViewMode(val id: String, val label: String) {
    CARDS("cards", "cards"),
    LIST("list", "list");

    companion object {
        fun fromId(id: String?): TabViewMode = when (id) {
            "list", "ps" -> LIST
            else -> CARDS
        }
    }
}

enum class HeroStyle(val id: String, val label: String) {
    SUNSET("sunset", "horizon sunset"),
    STARFIELD("starfield", "starfield"),
    RAIN("rain", "rain"),
    MOUNTAINS("mountains", "mountain contours"),
    ORBIT("orbit", "orbit"),
    OFF("off", "off");

    companion object {
        fun fromId(id: String?): HeroStyle = entries.firstOrNull { it.id == id } ?: SUNSET
    }
}

enum class SpeedDialStyle(val id: String, val label: String) {
    ICONS("icons", "icons"),
    LIST("list", "list"),
    TILES("tiles", "large tiles");

    companion object {
        fun fromId(id: String?): SpeedDialStyle = entries.firstOrNull { it.id == id } ?: ICONS
    }
}

enum class RouteMode(val id: String, val label: String) {
    DIRECT("direct", "direct"),
    SECURE_DNS("secure_dns", "secure dns"),
    TOR("tor", "tor");

    companion object {
        fun fromId(id: String?): RouteMode = entries.firstOrNull { it.id == id } ?: DIRECT
    }
}

enum class DnsPreset(
    val id: String,
    val label: String,
    val dohUrl: String,
    val bootstrapIps: List<String>
) {
    CLOUDFLARE(
        id = "cloudflare",
        label = "Cloudflare",
        dohUrl = "https://cloudflare-dns.com/dns-query",
        bootstrapIps = listOf("1.1.1.1", "1.0.0.1")
    ),
    QUAD9(
        id = "quad9",
        label = "Quad9",
        dohUrl = "https://dns.quad9.net/dns-query",
        bootstrapIps = listOf("9.9.9.9", "149.112.112.112")
    ),
    ADGUARD(
        id = "adguard",
        label = "AdGuard",
        dohUrl = "https://dns.adguard-dns.com/dns-query",
        bootstrapIps = listOf("94.140.14.14", "94.140.15.15")
    );

    companion object {
        fun fromId(id: String?): DnsPreset = entries.firstOrNull { it.id == id } ?: CLOUDFLARE
    }
}

enum class TorBridgeMode(val id: String, val label: String) {
    NONE("none", "none (direct guard)"),
    SNOWFLAKE("snowflake", "snowflake"),
    OBFS4("obfs4", "obfs4");

    companion object {
        fun fromId(id: String?): TorBridgeMode = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class GestureAction(val id: String, val label: String) {
    DISABLED("disabled", "disabled"),
    SWITCH_TABS("switch_tabs", "switch tabs"),
    OPEN_TABS("open_tabs", "open tab overview"),
    QUICK_ACTIONS("quick_actions", "open quick actions"),
    TAB_TRAIL("tab_trail", "show tab trail"),
    NEW_TAB("new_tab", "new tab"),
    CLOSE_TAB("close_tab", "close tab"),
    READER_MODE("reader_mode", "toggle reader"),
    FOCUS_MODE("focus_mode", "toggle focus mode"),
    URL_OPTIONS("url_options", "url copy/paste menu");

    companion object {
        fun fromId(id: String?, fallback: GestureAction): GestureAction =
            entries.firstOrNull { it.id == id } ?: fallback
    }
}

enum class StartGreetingMode(val id: String, val label: String) {
    TIME("time", "time of day"),
    PROMPT("prompt", "ready to hop_"),
    MINIMAL("minimal", "domain prompt"),
    NONE("none", "none");

    companion object {
        fun fromId(id: String?): StartGreetingMode = entries.firstOrNull { it.id == id } ?: TIME
    }
}

data class HopSettings(
    val themeId: HopThemeId = HopThemeId.INK,
    val customAccentHex: String = "",
    val fullCustomThemeSeed: String = "",
    val fullCustomThemeLight: Boolean = false,
    val siteThemeColorTint: Boolean = false,
    val cornerRadiusDp: Int = 2,
    val uiFontChoice: AppFontChoice = AppFontChoice.MONO,
    val uiFontScale: Float = 1.0f,
    val uiDensity: UiDensity = UiDensity.COZY,
    val iconStrokeScale: Float = 1.0f,
    val barPosition: BarPosition = BarPosition.BOTTOM,
    val tickerPosition: BarPosition = BarPosition.TOP,
    val animSpeed: AnimSpeed = AnimSpeed.NORMAL,
    val hapticsEnabled: Boolean = true,
    val bootLineEnabled: Boolean = true,
    val focusMode: Boolean = false,
    val defaultSearchEngineId: String = "ddg",
    val searchSuggestionsEnabled: Boolean = true,
    val heroStyle: HeroStyle = HeroStyle.SUNSET,
    val userName: String = "",
    val userNamePrompted: Boolean = false,
    val startShowWordmark: Boolean = true,
    val startShowSpeedDial: Boolean = true,
    val startShowRecentTabs: Boolean = true,
    val startShowStats: Boolean = true,
    val startGreeting: StartGreetingMode = StartGreetingMode.TIME,
    val startBlockOrder: String = "hero,command,speeddial,recent,stats",
    val speedDialStyle: SpeedDialStyle = SpeedDialStyle.ICONS,
    val wallpaperPath: String = "",
    val wallpaperDim: Float = 0.55f,
    val wallpaperBlur: Float = 0f,
    val wallpaperCropScale: Float = 1f,
    val wallpaperCropOffsetX: Float = 0f,
    val wallpaperCropOffsetY: Float = 0f,
    val quickActionsOrder: String = "new_tab,private,bookmark,reader,split,qr,focus,settings",
    val adBlockEnabled: Boolean = true,
    val weeklyFilterUpdate: Boolean = true,
    val lastFilterUpdateMs: Long = 0L,
    val httpsFirst: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val safeBrowsingEnabled: Boolean = true,
    val clearOnExit: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val immersiveMode: Boolean = false,
    val autoHideToolbar: Boolean = true,
    val swipeBarToSwitchTabs: Boolean = true,
    val pullToRefreshEnabled: Boolean = true,
    val textZoom: Int = 100,
    val dataSaverImageMode: DataSaverImageMode = DataSaverImageMode.NORMAL,
    val blockAutoplay: Boolean = true,
    val blockWebFonts: Boolean = false,
    val javaScriptEnabled: Boolean = true,
    val readerFont: ReaderFont = ReaderFont.SERIF,
    val readerFontSizeSp: Int = 18,
    val readerWidth: ReaderWidthMode = ReaderWidthMode.MEDIUM,
    val readerTheme: ReaderThemeMode = ReaderThemeMode.APP,
    val trackersBlockedTotal: Long = 0L,
    val dataSavedBytes: Long = 0L,
    val tabViewMode: TabViewMode = TabViewMode.CARDS,
    val gestureSwipeBar: GestureAction = GestureAction.SWITCH_TABS,
    val gestureSwipeUpBar: GestureAction = GestureAction.QUICK_ACTIONS,
    val gestureLongPressBack: GestureAction = GestureAction.TAB_TRAIL,
    val gestureLongPressBar: GestureAction = GestureAction.URL_OPTIONS,
    val tutorialCompleted: Boolean = false,
    val routeMode: RouteMode = RouteMode.DIRECT,
    val dnsPreset: DnsPreset = DnsPreset.CLOUDFLARE,
    val torBridgeMode: TorBridgeMode = TorBridgeMode.NONE,
    val torCustomBridgeLine: String = "",
    val blockMixedContent: Boolean = true,
    val strictHttpsOnly: Boolean = false,
    val globalPrivacyControl: Boolean = true,
    val stripRequestedWith: Boolean = true,
    val antiFingerprint: Boolean = true,
    val blockWebRtcLeaks: Boolean = true,
    val externalAppPrompt: Boolean = true,
    val backForwardCache: Boolean = true,
    val webAuthnEnabled: Boolean = true
)

class HopPreferences(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val CUSTOM_ACCENT = stringPreferencesKey("custom_accent")
        val FULL_CUSTOM_SEED = stringPreferencesKey("full_custom_seed")
        val FULL_CUSTOM_LIGHT = booleanPreferencesKey("full_custom_light")
        val SITE_THEME_COLOR = booleanPreferencesKey("site_theme_color")
        val CORNER_RADIUS = intPreferencesKey("corner_radius")
        val UI_FONT = stringPreferencesKey("ui_font")
        val UI_FONT_SCALE = floatPreferencesKey("ui_font_scale")
        val UI_DENSITY = stringPreferencesKey("ui_density")
        val ICON_WEIGHT = floatPreferencesKey("icon_weight")
        val BAR_POSITION = stringPreferencesKey("bar_position")
        val TICKER_POSITION = stringPreferencesKey("ticker_position")
        val ANIM_SPEED = stringPreferencesKey("anim_speed")
        val HAPTICS = booleanPreferencesKey("haptics")
        val BOOT_LINE = booleanPreferencesKey("boot_line")
        val FOCUS_MODE = booleanPreferencesKey("focus_mode")
        val DEFAULT_ENGINE = stringPreferencesKey("default_engine")
        val SEARCH_SUGGESTIONS = booleanPreferencesKey("search_suggestions")
        val HERO_STYLE = stringPreferencesKey("hero_style")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_NAME_PROMPTED = booleanPreferencesKey("user_name_prompted")
        val START_WORDMARK = booleanPreferencesKey("start_wordmark")
        val START_SPEED_DIAL = booleanPreferencesKey("start_speed_dial")
        val START_RECENT_TABS = booleanPreferencesKey("start_recent_tabs")
        val START_STATS = booleanPreferencesKey("start_stats")
        val START_GREETING = stringPreferencesKey("start_greeting")
        val START_BLOCK_ORDER = stringPreferencesKey("start_block_order")
        val SPEED_DIAL_STYLE = stringPreferencesKey("speed_dial_style")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val WALLPAPER_BLUR = floatPreferencesKey("wallpaper_blur")
        val WALLPAPER_CROP_SCALE = floatPreferencesKey("wallpaper_crop_scale")
        val WALLPAPER_CROP_X = floatPreferencesKey("wallpaper_crop_x")
        val WALLPAPER_CROP_Y = floatPreferencesKey("wallpaper_crop_y")
        val QUICK_ACTIONS = stringPreferencesKey("quick_actions")
        val ADBLOCK_ENABLED = booleanPreferencesKey("adblock_enabled")
        val WEEKLY_FILTER_UPDATE = booleanPreferencesKey("weekly_filter_update")
        val LAST_FILTER_UPDATE = longPreferencesKey("last_filter_update")
        val HTTPS_FIRST = booleanPreferencesKey("https_first")
        val BLOCK_3P_COOKIES = booleanPreferencesKey("block_3p_cookies")
        val SAFE_BROWSING = booleanPreferencesKey("safe_browsing")
        val CLEAR_ON_EXIT = booleanPreferencesKey("clear_on_exit")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val IMMERSIVE_MODE = booleanPreferencesKey("immersive_mode")
        val AUTO_HIDE_TOOLBAR = booleanPreferencesKey("auto_hide_toolbar")
        val SWIPE_BAR_TABS = booleanPreferencesKey("swipe_bar_tabs")
        val PULL_TO_REFRESH = booleanPreferencesKey("pull_to_refresh")
        val TEXT_ZOOM = intPreferencesKey("text_zoom")
        val DATA_SAVER_IMAGES = stringPreferencesKey("data_saver_images")
        val BLOCK_AUTOPLAY = booleanPreferencesKey("block_autoplay")
        val BLOCK_WEB_FONTS = booleanPreferencesKey("block_web_fonts")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val READER_FONT = stringPreferencesKey("reader_font")
        val READER_FONT_SIZE = intPreferencesKey("reader_font_size")
        val READER_WIDTH = stringPreferencesKey("reader_width")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val TRACKERS_BLOCKED = longPreferencesKey("trackers_blocked")
        val DATA_SAVED_BYTES = longPreferencesKey("data_saved_bytes")
        val TAB_VIEW_MODE = stringPreferencesKey("tab_view_mode")
        val G_SWIPE_BAR = stringPreferencesKey("g_swipe_bar")
        val G_SWIPE_UP = stringPreferencesKey("g_swipe_up")
        val G_LONG_BACK = stringPreferencesKey("g_long_back")
        val G_LONG_BAR = stringPreferencesKey("g_long_bar")
        val TUTORIAL_DONE = booleanPreferencesKey("tutorial_done")
        val ROUTE_MODE = stringPreferencesKey("route_mode")
        val DNS_PRESET = stringPreferencesKey("dns_preset")
        val TOR_BRIDGE_MODE = stringPreferencesKey("tor_bridge_mode")
        val TOR_CUSTOM_BRIDGE = stringPreferencesKey("tor_custom_bridge")
        val BLOCK_MIXED_CONTENT = booleanPreferencesKey("block_mixed_content")
        val STRICT_HTTPS_ONLY = booleanPreferencesKey("strict_https_only")
        val GLOBAL_PRIVACY_CONTROL = booleanPreferencesKey("global_privacy_control")
        val STRIP_REQUESTED_WITH = booleanPreferencesKey("strip_requested_with")
        val ANTI_FINGERPRINT = booleanPreferencesKey("anti_fingerprint")
        val BLOCK_WEBRTC_LEAKS = booleanPreferencesKey("block_webrtc_leaks")
        val EXTERNAL_APP_PROMPT = booleanPreferencesKey("external_app_prompt")
        val BACK_FORWARD_CACHE = booleanPreferencesKey("back_forward_cache")
        val WEBAUTHN_ENABLED = booleanPreferencesKey("webauthn_enabled")
    }

    val settingsFlow: Flow<HopSettings> = context.hopDataStore.data.map { prefs ->
        HopSettings(
            themeId = HopThemeId.fromId(prefs[Keys.THEME_ID]),
            customAccentHex = prefs[Keys.CUSTOM_ACCENT] ?: "",
            fullCustomThemeSeed = prefs[Keys.FULL_CUSTOM_SEED] ?: "",
            fullCustomThemeLight = prefs[Keys.FULL_CUSTOM_LIGHT] ?: false,
            siteThemeColorTint = prefs[Keys.SITE_THEME_COLOR] ?: false,
            cornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 2,
            uiFontChoice = AppFontChoice.fromId(prefs[Keys.UI_FONT]),
            uiFontScale = prefs[Keys.UI_FONT_SCALE] ?: 1.0f,
            uiDensity = UiDensity.fromId(prefs[Keys.UI_DENSITY]),
            iconStrokeScale = prefs[Keys.ICON_WEIGHT] ?: 1.0f,
            barPosition = BarPosition.fromId(prefs[Keys.BAR_POSITION]),
            tickerPosition = BarPosition.fromId(prefs[Keys.TICKER_POSITION] ?: "top"),
            animSpeed = AnimSpeed.fromId(prefs[Keys.ANIM_SPEED]),
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            bootLineEnabled = prefs[Keys.BOOT_LINE] ?: true,
            focusMode = prefs[Keys.FOCUS_MODE] ?: false,
            defaultSearchEngineId = prefs[Keys.DEFAULT_ENGINE] ?: "ddg",
            searchSuggestionsEnabled = prefs[Keys.SEARCH_SUGGESTIONS] ?: true,
            heroStyle = HeroStyle.fromId(prefs[Keys.HERO_STYLE]),
            userName = prefs[Keys.USER_NAME] ?: "",
            userNamePrompted = prefs[Keys.USER_NAME_PROMPTED] ?: false,
            startShowWordmark = prefs[Keys.START_WORDMARK] ?: true,
            startShowSpeedDial = prefs[Keys.START_SPEED_DIAL] ?: true,
            startShowRecentTabs = prefs[Keys.START_RECENT_TABS] ?: true,
            startShowStats = prefs[Keys.START_STATS] ?: true,
            startGreeting = StartGreetingMode.fromId(prefs[Keys.START_GREETING]),
            startBlockOrder = prefs[Keys.START_BLOCK_ORDER] ?: "hero,command,speeddial,recent,stats",
            speedDialStyle = SpeedDialStyle.fromId(prefs[Keys.SPEED_DIAL_STYLE]),
            wallpaperPath = prefs[Keys.WALLPAPER_PATH] ?: "",
            wallpaperDim = prefs[Keys.WALLPAPER_DIM] ?: 0.55f,
            wallpaperBlur = prefs[Keys.WALLPAPER_BLUR] ?: 0f,
            wallpaperCropScale = prefs[Keys.WALLPAPER_CROP_SCALE] ?: 1f,
            wallpaperCropOffsetX = prefs[Keys.WALLPAPER_CROP_X] ?: 0f,
            wallpaperCropOffsetY = prefs[Keys.WALLPAPER_CROP_Y] ?: 0f,
            quickActionsOrder = prefs[Keys.QUICK_ACTIONS] ?: "new_tab,private,bookmark,reader,split,qr,focus,settings",
            adBlockEnabled = prefs[Keys.ADBLOCK_ENABLED] ?: true,
            weeklyFilterUpdate = prefs[Keys.WEEKLY_FILTER_UPDATE] ?: true,
            lastFilterUpdateMs = prefs[Keys.LAST_FILTER_UPDATE] ?: 0L,
            httpsFirst = prefs[Keys.HTTPS_FIRST] ?: true,
            blockThirdPartyCookies = prefs[Keys.BLOCK_3P_COOKIES] ?: true,
            safeBrowsingEnabled = prefs[Keys.SAFE_BROWSING] ?: true,
            clearOnExit = prefs[Keys.CLEAR_ON_EXIT] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            immersiveMode = prefs[Keys.IMMERSIVE_MODE] ?: false,
            autoHideToolbar = prefs[Keys.AUTO_HIDE_TOOLBAR] ?: true,
            swipeBarToSwitchTabs = prefs[Keys.SWIPE_BAR_TABS] ?: true,
            pullToRefreshEnabled = prefs[Keys.PULL_TO_REFRESH] ?: true,
            textZoom = prefs[Keys.TEXT_ZOOM] ?: 100,
            dataSaverImageMode = DataSaverImageMode.fromId(prefs[Keys.DATA_SAVER_IMAGES]),
            blockAutoplay = prefs[Keys.BLOCK_AUTOPLAY] ?: true,
            blockWebFonts = prefs[Keys.BLOCK_WEB_FONTS] ?: false,
            javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            readerFont = ReaderFont.fromId(prefs[Keys.READER_FONT]),
            readerFontSizeSp = prefs[Keys.READER_FONT_SIZE] ?: 18,
            readerWidth = ReaderWidthMode.fromId(prefs[Keys.READER_WIDTH]),
            readerTheme = ReaderThemeMode.fromId(prefs[Keys.READER_THEME]),
            trackersBlockedTotal = prefs[Keys.TRACKERS_BLOCKED] ?: 0L,
            dataSavedBytes = prefs[Keys.DATA_SAVED_BYTES] ?: 0L,
            tabViewMode = TabViewMode.fromId(prefs[Keys.TAB_VIEW_MODE]),
            gestureSwipeBar = GestureAction.fromId(prefs[Keys.G_SWIPE_BAR], GestureAction.SWITCH_TABS),
            gestureSwipeUpBar = GestureAction.fromId(prefs[Keys.G_SWIPE_UP], GestureAction.QUICK_ACTIONS),
            gestureLongPressBack = GestureAction.fromId(prefs[Keys.G_LONG_BACK], GestureAction.TAB_TRAIL),
            gestureLongPressBar = GestureAction.fromId(prefs[Keys.G_LONG_BAR], GestureAction.URL_OPTIONS),
            tutorialCompleted = prefs[Keys.TUTORIAL_DONE] ?: false,
            routeMode = RouteMode.fromId(prefs[Keys.ROUTE_MODE]),
            dnsPreset = DnsPreset.fromId(prefs[Keys.DNS_PRESET]),
            torBridgeMode = TorBridgeMode.fromId(prefs[Keys.TOR_BRIDGE_MODE]),
            torCustomBridgeLine = prefs[Keys.TOR_CUSTOM_BRIDGE] ?: "",
            blockMixedContent = prefs[Keys.BLOCK_MIXED_CONTENT] ?: true,
            strictHttpsOnly = prefs[Keys.STRICT_HTTPS_ONLY] ?: false,
            globalPrivacyControl = prefs[Keys.GLOBAL_PRIVACY_CONTROL] ?: true,
            stripRequestedWith = prefs[Keys.STRIP_REQUESTED_WITH] ?: true,
            antiFingerprint = prefs[Keys.ANTI_FINGERPRINT] ?: true,
            blockWebRtcLeaks = prefs[Keys.BLOCK_WEBRTC_LEAKS] ?: true,
            externalAppPrompt = prefs[Keys.EXTERNAL_APP_PROMPT] ?: true,
            backForwardCache = prefs[Keys.BACK_FORWARD_CACHE] ?: true,
            webAuthnEnabled = prefs[Keys.WEBAUTHN_ENABLED] ?: true
        )
    }

    suspend fun setTheme(themeId: HopThemeId) {
        context.hopDataStore.edit {
            it[Keys.THEME_ID] = themeId.id
            it[Keys.FULL_CUSTOM_SEED] = ""
        }
    }

    suspend fun setFullCustomTheme(seedHex: String, forceLight: Boolean) {
        context.hopDataStore.edit {
            it[Keys.FULL_CUSTOM_SEED] = seedHex
            it[Keys.FULL_CUSTOM_LIGHT] = forceLight
            it[Keys.CUSTOM_ACCENT] = ""
        }
    }

    suspend fun setCustomAccent(hex: String) {
        context.hopDataStore.edit { it[Keys.CUSTOM_ACCENT] = hex }
    }

    suspend fun setDefaultSearchEngine(engineId: String) {
        context.hopDataStore.edit { it[Keys.DEFAULT_ENGINE] = engineId }
    }

    suspend fun setUserName(name: String, markPrompted: Boolean = true) {
        context.hopDataStore.edit {
            it[Keys.USER_NAME] = name.trim()
            if (markPrompted) it[Keys.USER_NAME_PROMPTED] = true
        }
    }

    suspend fun setWallpaperConfig(
        path: String,
        dim: Float,
        blur: Float,
        cropScale: Float,
        cropX: Float,
        cropY: Float
    ) {
        context.hopDataStore.edit {
            it[Keys.WALLPAPER_PATH] = path
            it[Keys.WALLPAPER_DIM] = dim.coerceIn(0f, 0.9f)
            it[Keys.WALLPAPER_BLUR] = blur.coerceIn(0f, 24f)
            it[Keys.WALLPAPER_CROP_SCALE] = cropScale.coerceIn(1f, 3f)
            it[Keys.WALLPAPER_CROP_X] = cropX.coerceIn(-1f, 1f)
            it[Keys.WALLPAPER_CROP_Y] = cropY.coerceIn(-1f, 1f)
        }
    }

    suspend fun setBoolean(keyName: String, value: Boolean) {
        context.hopDataStore.edit { prefs ->
            when (keyName) {
                "site_theme_color" -> prefs[Keys.SITE_THEME_COLOR] = value
                "haptics" -> prefs[Keys.HAPTICS] = value
                "boot_line" -> prefs[Keys.BOOT_LINE] = value
                "focus_mode" -> prefs[Keys.FOCUS_MODE] = value
                "search_suggestions" -> prefs[Keys.SEARCH_SUGGESTIONS] = value
                "user_name_prompted" -> prefs[Keys.USER_NAME_PROMPTED] = value
                "start_wordmark" -> prefs[Keys.START_WORDMARK] = value
                "start_speed_dial" -> prefs[Keys.START_SPEED_DIAL] = value
                "start_recent_tabs" -> prefs[Keys.START_RECENT_TABS] = value
                "start_stats" -> prefs[Keys.START_STATS] = value
                "adblock_enabled" -> prefs[Keys.ADBLOCK_ENABLED] = value
                "weekly_filter_update" -> prefs[Keys.WEEKLY_FILTER_UPDATE] = value
                "https_first" -> prefs[Keys.HTTPS_FIRST] = value
                "block_3p_cookies" -> prefs[Keys.BLOCK_3P_COOKIES] = value
                "safe_browsing" -> prefs[Keys.SAFE_BROWSING] = value
                "clear_on_exit" -> prefs[Keys.CLEAR_ON_EXIT] = value
                "biometric_lock" -> prefs[Keys.BIOMETRIC_LOCK] = value
                "immersive_mode" -> prefs[Keys.IMMERSIVE_MODE] = value
                "auto_hide_toolbar" -> prefs[Keys.AUTO_HIDE_TOOLBAR] = value
                "swipe_bar_tabs" -> prefs[Keys.SWIPE_BAR_TABS] = value
                "pull_to_refresh" -> prefs[Keys.PULL_TO_REFRESH] = value
                "block_autoplay" -> prefs[Keys.BLOCK_AUTOPLAY] = value
                "block_web_fonts" -> prefs[Keys.BLOCK_WEB_FONTS] = value
                "javascript_enabled" -> prefs[Keys.JAVASCRIPT_ENABLED] = value
                "tutorial_done" -> prefs[Keys.TUTORIAL_DONE] = value
                "block_mixed_content" -> prefs[Keys.BLOCK_MIXED_CONTENT] = value
                "strict_https_only" -> prefs[Keys.STRICT_HTTPS_ONLY] = value
                "global_privacy_control" -> prefs[Keys.GLOBAL_PRIVACY_CONTROL] = value
                "strip_requested_with" -> prefs[Keys.STRIP_REQUESTED_WITH] = value
                "anti_fingerprint" -> prefs[Keys.ANTI_FINGERPRINT] = value
                "block_webrtc_leaks" -> prefs[Keys.BLOCK_WEBRTC_LEAKS] = value
                "external_app_prompt" -> prefs[Keys.EXTERNAL_APP_PROMPT] = value
                "back_forward_cache" -> prefs[Keys.BACK_FORWARD_CACHE] = value
                "webauthn_enabled" -> prefs[Keys.WEBAUTHN_ENABLED] = value
            }
        }
    }

    suspend fun setInt(keyName: String, value: Int) {
        context.hopDataStore.edit { prefs ->
            when (keyName) {
                "corner_radius" -> prefs[Keys.CORNER_RADIUS] = value.coerceIn(0, 8)
                "text_zoom" -> prefs[Keys.TEXT_ZOOM] = value.coerceIn(50, 200)
                "reader_font_size" -> prefs[Keys.READER_FONT_SIZE] = value.coerceIn(13, 28)
            }
        }
    }

    suspend fun setFloat(keyName: String, value: Float) {
        context.hopDataStore.edit { prefs ->
            when (keyName) {
                "ui_font_scale" -> prefs[Keys.UI_FONT_SCALE] = value.coerceIn(0.85f, 1.25f)
                "icon_weight" -> prefs[Keys.ICON_WEIGHT] = value.coerceIn(0.8f, 1.4f)
                "wallpaper_dim" -> prefs[Keys.WALLPAPER_DIM] = value.coerceIn(0f, 0.9f)
                "wallpaper_blur" -> prefs[Keys.WALLPAPER_BLUR] = value.coerceIn(0f, 24f)
            }
        }
    }

    suspend fun setString(keyName: String, value: String) {
        context.hopDataStore.edit { prefs ->
            when (keyName) {
                "ui_font" -> prefs[Keys.UI_FONT] = value
                "ui_density" -> prefs[Keys.UI_DENSITY] = value
                "bar_position" -> prefs[Keys.BAR_POSITION] = value
                "ticker_position" -> prefs[Keys.TICKER_POSITION] = value
                "anim_speed" -> prefs[Keys.ANIM_SPEED] = value
                "hero_style" -> prefs[Keys.HERO_STYLE] = value
                "user_name" -> prefs[Keys.USER_NAME] = value
                "start_greeting" -> prefs[Keys.START_GREETING] = value
                "start_block_order" -> prefs[Keys.START_BLOCK_ORDER] = value
                "speed_dial_style" -> prefs[Keys.SPEED_DIAL_STYLE] = value
                "wallpaper_path" -> prefs[Keys.WALLPAPER_PATH] = value
                "quick_actions" -> prefs[Keys.QUICK_ACTIONS] = value
                "tab_view_mode" -> prefs[Keys.TAB_VIEW_MODE] = value
                "g_swipe_bar" -> prefs[Keys.G_SWIPE_BAR] = value
                "g_swipe_up" -> prefs[Keys.G_SWIPE_UP] = value
                "g_long_back" -> prefs[Keys.G_LONG_BACK] = value
                "g_long_bar" -> prefs[Keys.G_LONG_BAR] = value
                "route_mode" -> prefs[Keys.ROUTE_MODE] = value
                "dns_preset" -> prefs[Keys.DNS_PRESET] = value
                "tor_bridge_mode" -> prefs[Keys.TOR_BRIDGE_MODE] = value
                "tor_custom_bridge" -> prefs[Keys.TOR_CUSTOM_BRIDGE] = value
            }
        }
    }

    suspend fun resetThemeDefaults() {
        context.hopDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = HopThemeId.INK.id
            prefs[Keys.CUSTOM_ACCENT] = ""
            prefs[Keys.FULL_CUSTOM_SEED] = ""
            prefs[Keys.FULL_CUSTOM_LIGHT] = false
            prefs[Keys.SITE_THEME_COLOR] = false
            prefs[Keys.CORNER_RADIUS] = 2
            prefs[Keys.UI_FONT] = AppFontChoice.MONO.id
            prefs[Keys.UI_FONT_SCALE] = 1.0f
            prefs[Keys.UI_DENSITY] = UiDensity.COZY.id
            prefs[Keys.ICON_WEIGHT] = 1.0f
            prefs[Keys.BAR_POSITION] = BarPosition.BOTTOM.id
            prefs[Keys.ANIM_SPEED] = AnimSpeed.NORMAL.id
        }
    }

    suspend fun setTextZoom(zoom: Int) = setInt("text_zoom", zoom)
    suspend fun setDataSaverImageMode(mode: DataSaverImageMode) {
        context.hopDataStore.edit { it[Keys.DATA_SAVER_IMAGES] = mode.id }
    }
    suspend fun setReaderFont(font: ReaderFont) {
        context.hopDataStore.edit { it[Keys.READER_FONT] = font.id }
    }
    suspend fun setReaderFontSize(sizeSp: Int) = setInt("reader_font_size", sizeSp)
    suspend fun setReaderWidth(width: ReaderWidthMode) {
        context.hopDataStore.edit { it[Keys.READER_WIDTH] = width.id }
    }
    suspend fun setReaderTheme(theme: ReaderThemeMode) {
        context.hopDataStore.edit { it[Keys.READER_THEME] = theme.id }
    }

    suspend fun recordBlocked(bytesEstimate: Long = 18_432L) {
        context.hopDataStore.edit {
            it[Keys.TRACKERS_BLOCKED] = (it[Keys.TRACKERS_BLOCKED] ?: 0L) + 1L
            it[Keys.DATA_SAVED_BYTES] = (it[Keys.DATA_SAVED_BYTES] ?: 0L) + bytesEstimate
        }
    }

    suspend fun recordDataSaved(bytes: Long) {
        if (bytes <= 0L) return
        context.hopDataStore.edit {
            it[Keys.DATA_SAVED_BYTES] = (it[Keys.DATA_SAVED_BYTES] ?: 0L) + bytes
        }
    }

    suspend fun setLastFilterUpdateMs(ms: Long) {
        context.hopDataStore.edit { it[Keys.LAST_FILTER_UPDATE] = ms }
    }
}
