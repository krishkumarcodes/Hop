package com.showden.hop.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.showden.hop.BuildConfig
import com.showden.hop.data.db.DiagnosticLogEntity
import com.showden.hop.privacy.FilterStats
import com.showden.hop.ui.theme.JetBrainsMonoFamily
import com.showden.hop.ui.theme.LocalHopPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsScreen(
    logs: List<DiagnosticLogEntity>,
    filterStats: FilterStats,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalHopPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val webViewPkg = remember { WebViewCompat.getCurrentWebViewPackage(context) }
    val capabilities = remember {
        listOf(
            "MULTI_PROFILE" to WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE),
            "SAFE_BROWSING_ENABLE" to WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE),
            "BACK_FORWARD_CACHE" to WebViewFeature.isFeatureSupported(WebViewFeature.BACK_FORWARD_CACHE),
            "WEB_AUTHENTICATION" to WebViewFeature.isFeatureSupported(WebViewFeature.WEB_AUTHENTICATION),
            "REQUESTED_WITH_HEADER_ALLOW_LIST" to WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST),
            "MUTE_AUDIO" to WebViewFeature.isFeatureSupported(WebViewFeature.MUTE_AUDIO),
            "PROXY_OVERRIDE" to WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE),
            "ALGORITHMIC_DARKENING" to WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING),
            "FORCE_DARK" to WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK),
            "RENDERER_CLIENT" to WebViewFeature.isFeatureSupported(WebViewFeature.WEB_VIEW_RENDERER_CLIENT_BASIC_USAGE)
        )
    }

    val fmt = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        PanelTopBar(
            title = "diagnostics",
            onClose = onDismiss,
            actions = {
                TextButton(onClick = {
                    val report = buildString {
                        appendLine("HOP ${BuildConfig.VERSION_NAME} | Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                        appendLine("WebView: ${webViewPkg?.packageName} ${webViewPkg?.versionName}")
                        capabilities.forEach { (k, v) -> appendLine("  $k=$v") }
                        appendLine("Filters: domains=${filterStats.domainRuleCount}, paths=${filterStats.pathRuleCount}, remote=${filterStats.usingRemoteLists}")
                        appendLine("--- LOGS ---")
                        logs.forEach { l ->
                            appendLine("[${fmt.format(Date(l.timestamp))}] ${l.level}/${l.source}: ${l.message}")
                        }
                    }
                    clipboard.setText(AnnotatedString(report))
                }) {
                    Text("copy", color = palette.accent)
                }
                TextButton(onClick = onClearLogs) {
                    Text("clear", color = palette.danger)
                }
            }
        )

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("environment", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                    Text("app: HOP ${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.onSurface)
                    Text("android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.onSurface)
                    Text("webview: ${webViewPkg?.packageName ?: "unknown"} ${webViewPkg?.versionName ?: ""}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.onSurface)
                    capabilities.forEach { (name, supported) ->
                        Text(
                            text = "  $name: ${if (supported) "supported" else "unsupported"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (supported) palette.onSurface else palette.warning
                        )
                    }
                }
                HopDivider()
                HopSectionLabel("on-device logs [${logs.size}]")
                HopDivider()
            }

            if (logs.isEmpty()) {
                item {
                    Text(
                        text = "no error or crash logs recorded.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = palette.muted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "[${log.level}] ${log.source}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (log.level == "CRASH" || log.level == "SSL" || log.level == "ERROR") palette.danger else palette.warning
                            )
                            Text(
                                text = fmt.format(Date(log.timestamp)),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = palette.muted
                            )
                        }
                        Text(
                            text = log.message,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = palette.onSurface
                        )
                    }
                    HopDivider()
                }
            }
        }
    }
}

@Composable
fun LicensesScreen(onDismiss: () -> Unit) {
    val palette = LocalHopPalette.current
    val items = remember {
        listOf(
            Triple("AndroidX / Jetpack Compose / WebKit / Room / CameraX / Biometric", "Apache License 2.0", "Copyright The Android Open Source Project"),
            Triple("OkHttp", "Apache License 2.0", "Copyright Square, Inc."),
            Triple("ZXing Core", "Apache License 2.0", "Copyright ZXing authors"),
            Triple("JetBrains Mono", "SIL Open Font License 1.1", "Copyright JetBrains s.r.o."),
            Triple("Space Grotesk", "SIL Open Font License 1.1", "Copyright Florian Karsten"),
            Triple("Lora", "SIL Open Font License 1.1", "Copyright Cyreal"),
            Triple("Lucide Icons (adapted vector paths)", "ISC License", "Copyright Lucide Contributors"),
            Triple("EasyList & EasyPrivacy Filter Lists", "CC BY-SA 3.0 / GPLv3", "EasyList Authors (easylist.to)"),
            Triple("Readability Architecture Reference", "Apache License 2.0", "Inspired by Mozilla Readability"),
            Triple("Open-Source Browser Architecture References", "GPLv3 / MPL-2.0 / Apache-2.0", "Studied Fulguris, EinkBro, FOSS Browser, DuckDuckGo Android for WebView & privacy patterns; all HOP UI & code written fresh.")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        PanelTopBar(title = "open source licenses", onClose = onDismiss)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(items) { (name, license, copyright) ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(name, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily), color = palette.onBackground)
                    Text(license, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.accent)
                    Text(copyright, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = palette.muted)
                }
                HopDivider()
            }
        }
    }
}
