package com.showden.hop.route

import android.content.Context
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.showden.hop.data.db.DiagnosticLogDao
import com.showden.hop.data.db.DiagnosticLogEntity
import com.showden.hop.data.prefs.DnsPreset
import com.showden.hop.data.prefs.RouteMode
import com.showden.hop.data.prefs.TorBridgeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import kotlin.coroutines.resume

enum class RouteStatus {
    DIRECT,
    CONNECTING,
    CONNECTED,
    FAILED
}

data class RouteState(
    val mode: RouteMode = RouteMode.DIRECT,
    val status: RouteStatus = RouteStatus.DIRECT,
    val dnsPreset: DnsPreset = DnsPreset.CLOUDFLARE,
    val bridgeMode: TorBridgeMode = TorBridgeMode.NONE,
    val bootstrapPct: Int = 0,
    val statusMessage: String = "direct connection",
    val verifiedSummary: String = "",
    val lastError: String? = null,
    val proxyOverrideSupported: Boolean = true
)

/**
 * Coordinates HOP-only Route modes (direct / secure dns / tor) using androidx.webkit.ProxyController.
 * Never silently falls back to direct on proxy failure and never adds ProxyConfig.addDirect().
 */
class RouteManager(
    private val context: Context,
    private val diagnosticLogDao: DiagnosticLogDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainExecutor = Executor { runnable ->
        CoroutineScope(Dispatchers.Main).launch { runnable.run() }
    }

    private val dnsProxy = SecureDnsProxyServer()
    private val torController = TorRouteController(context)

    private var activeJob: Job? = null

    private val _state = MutableStateFlow(
        RouteState(
            proxyOverrideSupported = WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
        )
    )
    val state: StateFlow<RouteState> = _state.asStateFlow()

    fun applyRoute(
        mode: RouteMode,
        dnsPreset: DnsPreset,
        bridgeMode: TorBridgeMode,
        customBridgeLine: String
    ) {
        activeJob?.cancel()
        activeJob = scope.launch {
            val proxySupported = WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
            when (mode) {
                RouteMode.DIRECT -> {
                    dnsProxy.stop()
                    torController.stopTor()
                    if (proxySupported) {
                        clearWebViewProxy()
                    }
                    _state.value = RouteState(
                        mode = RouteMode.DIRECT,
                        status = RouteStatus.DIRECT,
                        dnsPreset = dnsPreset,
                        bridgeMode = bridgeMode,
                        bootstrapPct = 0,
                        statusMessage = "direct connection",
                        verifiedSummary = "",
                        lastError = null,
                        proxyOverrideSupported = proxySupported
                    )
                }

                RouteMode.SECURE_DNS -> {
                    torController.stopTor()
                    if (!proxySupported) {
                        val msg = "Android WebView PROXY_OVERRIDE unavailable on this device"
                        logRouteError("SecureDNS", msg)
                        _state.value = RouteState(
                            mode = RouteMode.SECURE_DNS,
                            status = RouteStatus.FAILED,
                            dnsPreset = dnsPreset,
                            bridgeMode = bridgeMode,
                            statusMessage = "unsupported WebView proxy",
                            lastError = msg,
                            proxyOverrideSupported = false
                        )
                        return@launch
                    }

                    _state.value = RouteState(
                        mode = RouteMode.SECURE_DNS,
                        status = RouteStatus.CONNECTING,
                        dnsPreset = dnsPreset,
                        bridgeMode = bridgeMode,
                        statusMessage = "starting ${dnsPreset.label} DoH resolver...",
                        proxyOverrideSupported = true
                    )

                    val portRes = runCatching { dnsProxy.start(dnsPreset) }
                    val localPort = portRes.getOrNull()
                    if (localPort == null || localPort <= 0) {
                        val err = portRes.exceptionOrNull()?.message ?: "Unable to bind DoH loopback proxy"
                        logRouteError("SecureDNS", err)
                        // Pin invalid loopback proxy instead of falling back to direct
                        setWebViewProxy("http://127.0.0.1:9")
                        _state.value = _state.value.copy(
                            status = RouteStatus.FAILED,
                            statusMessage = "secure dns failed",
                            lastError = err
                        )
                        return@launch
                    }

                    val verified = dnsProxy.verifyProxyConnectivity()
                    if (verified.isSuccess) {
                        // Never call addDirect(): WebView must strictly use this DoH proxy
                        setWebViewProxy("http://127.0.0.1:$localPort")
                        _state.value = RouteState(
                            mode = RouteMode.SECURE_DNS,
                            status = RouteStatus.CONNECTED,
                            dnsPreset = dnsPreset,
                            bridgeMode = bridgeMode,
                            bootstrapPct = 100,
                            statusMessage = "${dnsPreset.label} DoH active",
                            verifiedSummary = verified.getOrNull().orEmpty(),
                            lastError = null,
                            proxyOverrideSupported = true
                        )
                    } else {
                        val err = verified.exceptionOrNull()?.message ?: "DoH connectivity check failed"
                        logRouteError("SecureDNS", err)
                        setWebViewProxy("http://127.0.0.1:$localPort")
                        _state.value = RouteState(
                            mode = RouteMode.SECURE_DNS,
                            status = RouteStatus.FAILED,
                            dnsPreset = dnsPreset,
                            bridgeMode = bridgeMode,
                            bootstrapPct = 0,
                            statusMessage = "${dnsPreset.label} DoH check failed (no direct fallback)",
                            lastError = err,
                            proxyOverrideSupported = true
                        )
                    }
                }

                RouteMode.TOR -> {
                    dnsProxy.stop()
                    if (!proxySupported) {
                        val msg = "Android WebView PROXY_OVERRIDE unavailable on this device"
                        logRouteError("Tor", msg)
                        _state.value = RouteState(
                            mode = RouteMode.TOR,
                            status = RouteStatus.FAILED,
                            dnsPreset = dnsPreset,
                            bridgeMode = bridgeMode,
                            statusMessage = "unsupported WebView proxy",
                            lastError = msg,
                            proxyOverrideSupported = false
                        )
                        return@launch
                    }

                    // Pin non-routing loopback immediately while bootstrapping so zero traffic leaks direct
                    setWebViewProxy("http://127.0.0.1:9")
                    _state.value = RouteState(
                        mode = RouteMode.TOR,
                        status = RouteStatus.CONNECTING,
                        dnsPreset = dnsPreset,
                        bridgeMode = bridgeMode,
                        bootstrapPct = 5,
                        statusMessage = "bootstrapping tor...",
                        proxyOverrideSupported = true
                    )

                    val startRes = torController.startTor(bridgeMode, customBridgeLine) { snap ->
                        _state.value = _state.value.copy(
                            bootstrapPct = snap.bootstrapPct,
                            statusMessage = "tor ${snap.bootstrapPct}% · ${snap.summary}"
                        )
                    }

                    if (startRes.isSuccess) {
                        val snap = startRes.getOrThrow()
                        val proxyRule = when {
                            snap.httpPort > 0 -> "http://127.0.0.1:${snap.httpPort}"
                            snap.socksPort > 0 -> "socks5://127.0.0.1:${snap.socksPort}"
                            else -> "http://127.0.0.1:9"
                        }
                        setWebViewProxy(proxyRule)
                        _state.value = RouteState(
                            mode = RouteMode.TOR,
                            status = RouteStatus.CONNECTED,
                            dnsPreset = dnsPreset,
                            bridgeMode = bridgeMode,
                            bootstrapPct = 100,
                            statusMessage = "tor connected",
                            verifiedSummary = snap.summary,
                            lastError = null,
                            proxyOverrideSupported = true
                        )
                    } else {
                        val err = startRes.exceptionOrNull()?.message ?: "Tor bootstrap failed"
                        logRouteError("Tor", err)
                        // Keep WebView pointed at blackhole loopback — never silently drop to direct
                        setWebViewProxy("http://127.0.0.1:9")
                        _state.value = RouteState(
                            mode = RouteMode.TOR,
                            status = RouteStatus.FAILED,
                            dnsPreset = dnsPreset,
                            bridgeMode = bridgeMode,
                            bootstrapPct = 0,
                            statusMessage = "tor failed (blocked direct fallback)",
                            lastError = err,
                            proxyOverrideSupported = true
                        )
                    }
                }
            }
        }
    }

    suspend fun requestNewTorIdentity(): Result<Unit> {
        val res = torController.newIdentity()
        if (res.isSuccess) {
            _state.value = _state.value.copy(statusMessage = "new tor circuit requested")
        }
        return res
    }

    private suspend fun setWebViewProxy(proxyRule: String) {
        suspendCancellableCoroutine { cont ->
            val config = ProxyConfig.Builder()
                .addProxyRule(proxyRule)
                .build()
            ProxyController.getInstance().setProxyOverride(config, mainExecutor) {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    private suspend fun clearWebViewProxy() {
        suspendCancellableCoroutine { cont ->
            ProxyController.getInstance().clearProxyOverride(mainExecutor) {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    private fun logRouteError(source: String, message: String) {
        scope.launch {
            diagnosticLogDao.insert(DiagnosticLogEntity(level = "ERROR", source = source, message = message))
            diagnosticLogDao.trimOld()
        }
    }
}
