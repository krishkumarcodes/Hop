package com.showden.hop.route

import IPtProxy.Controller
import IPtProxy.IPtProxy
import IPtProxy.OnTransportEvents
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.Build
import android.os.IBinder
import com.showden.hop.data.prefs.TorBridgeMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.torproject.jni.TorService
import java.io.File
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

data class TorRuntimeSnapshot(
    val running: Boolean = false,
    val bootstrapPct: Int = 0,
    val httpPort: Int = -1,
    val socksPort: Int = -1,
    val summary: String = "idle",
    val error: String? = null
)

class TorRouteController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var torService: TorService? = null
    private var boundDeferred: CompletableDeferred<TorService>? = null
    private var isBound = false
    private var statusReceiverRegistered = false
    private var iptController: Controller? = null
    private var pollJob: Job? = null

    private var onProgressCallback: ((TorRuntimeSnapshot) -> Unit)? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? TorService.LocalBinder
            val svc = binder?.service
            torService = svc
            if (svc != null) {
                boundDeferred?.complete(svc)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            torService = null
        }
    }

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val status = intent?.getStringExtra(TorService.EXTRA_STATUS) ?: return
            when (status) {
                TorService.STATUS_ON -> readBootstrapAndNotify()
                TorService.STATUS_STARTING -> readBootstrapAndNotify()
                TorService.STATUS_OFF -> {
                    onProgressCallback?.invoke(
                        TorRuntimeSnapshot(running = false, bootstrapPct = 0, summary = "stopped")
                    )
                }
            }
        }
    }

    suspend fun startTor(
        bridgeMode: TorBridgeMode,
        customBridgeLine: String,
        onSnapshot: (TorRuntimeSnapshot) -> Unit
    ): Result<TorRuntimeSnapshot> = withContext(Dispatchers.IO) {
        onProgressCallback = onSnapshot
        stopTorInternal(clearCallback = false)

        runCatching {
            val ptPort = if (bridgeMode != TorBridgeMode.NONE) {
                startPluggableTransport(bridgeMode)
            } else -1

            writeTorrc(bridgeMode, ptPort, customBridgeLine)
            registerStatusReceiver()

            val deferred = CompletableDeferred<TorService>()
            boundDeferred = deferred

            val intent = Intent(context, TorService::class.java).apply {
                action = TorService.ACTION_START
            }
            context.startService(intent)
            isBound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE)

            val service = withTimeoutOrNull(15_000L) { deferred.await() }
                ?: error("Timed out binding TorService")

            // Wait up to 90s for Tor bootstrap to reach 100% and expose HTTPTunnelPort / SocksPort
            var latest = TorRuntimeSnapshot(running = true, bootstrapPct = 5, summary = "starting tor daemon...")
            onSnapshot(latest)

            val deadline = System.currentTimeMillis() + 90_000L
            while (System.currentTimeMillis() < deadline && isActive) {
                val info = runCatching { service.getInfo("status/bootstrap-phase") }.getOrNull().orEmpty()
                val pct = Regex("PROGRESS=(\\d+)").find(info)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: latest.bootstrapPct
                val summaryText = Regex("SUMMARY=\"([^\"]+)\"").find(info)?.groupValues?.getOrNull(1)
                    ?: if (pct >= 100) "connected" else "bootstrapping tor ($pct%)"
                val httpPort = runCatching { service.httpTunnelPort }.getOrDefault(-1)
                val socksPort = runCatching { service.socksPort }.getOrDefault(-1)

                latest = TorRuntimeSnapshot(
                    running = true,
                    bootstrapPct = pct,
                    httpPort = httpPort,
                    socksPort = socksPort,
                    summary = summaryText
                )
                onSnapshot(latest)

                if (pct >= 100 && (httpPort > 0 || socksPort > 0)) {
                    break
                }
                delay(650L)
            }

            if (latest.httpPort <= 0 && latest.socksPort <= 0) {
                error("Tor failed to open local proxy port (bootstrap ${latest.bootstrapPct}%)")
            }

            // Real HTTP verification through the Tor local proxy before reporting connected
            verifyConnectivityThroughTor(latest.httpPort, latest.socksPort).getOrThrow()

            startKeepPolling()
            latest.copy(bootstrapPct = 100, summary = "tor circuit verified")
        }.onFailure {
            stopTorInternal(clearCallback = true)
        }
    }

    suspend fun verifyConnectivityThroughTor(httpPort: Int, socksPort: Int): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val proxy = when {
                    httpPort > 0 -> Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", httpPort))
                    socksPort > 0 -> Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", socksPort))
                    else -> error("No active Tor proxy port")
                }
                val client = OkHttpClient.Builder()
                    .proxy(proxy)
                    .connectTimeout(25, TimeUnit.SECONDS)
                    .readTimeout(25, TimeUnit.SECONDS)
                    .build()
                val req = Request.Builder()
                    .url("https://check.torproject.org/api/ip")
                    .get()
                    .header("User-Agent", "HOP-RouteCheck/3.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Tor check returned HTTP ${resp.code}")
                    val body = resp.body?.string().orEmpty()
                    if (body.contains("\"IsTor\":true")) "exit verified (Tor)" else "HTTP ${resp.code} via Tor"
                }
            }
        }

    suspend fun newIdentity(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = torService?.torControlConnection ?: error("Tor control connection unavailable")
            conn.signal("NEWNYM")
        }
    }

    fun stopTor() {
        stopTorInternal(clearCallback = true)
    }

    private fun stopTorInternal(clearCallback: Boolean) {
        pollJob?.cancel()
        pollJob = null
        if (clearCallback) onProgressCallback = null
        runCatching { iptController?.stop(IPtProxy.Snowflake) }
        runCatching { iptController?.stop(IPtProxy.Obfs4) }
        iptController = null
        if (isBound) {
            runCatching { context.unbindService(connection) }
            isBound = false
        }
        runCatching { torService?.torControlConnection?.shutdownTor("HALT") }
        runCatching { context.stopService(Intent(context, TorService::class.java)) }
        torService = null
        unregisterStatusReceiver()
    }

    private fun startPluggableTransport(mode: TorBridgeMode): Int {
        val ptDir = File(context.filesDir, "ipt_state").apply { mkdirs() }
        val controller = IPtProxy.newController(
            ptDir.absolutePath,
            false,
            false,
            "ipt.log",
            object : OnTransportEvents {
                override fun connected(transport: String?) = Unit
                override fun error(transport: String?, exception: Exception?) = Unit
                override fun stopped(transport: String?, exception: Exception?) = Unit
            }
        )
        iptController = controller
        return when (mode) {
            TorBridgeMode.SNOWFLAKE -> {
                controller.setSnowflakeIceServers("stun:stun.l.google.com:19302,stun:stun.antisip.com:3478,stun:stun.voip.blackberry.com:3478")
                controller.setSnowflakeBrokerUrl("https://snowflake-broker.torproject.net.global.prod.fastly.net/")
                controller.setSnowflakeFrontDomains("github.githubassets.com")
                controller.start(IPtProxy.Snowflake, "")
                controller.port(IPtProxy.Snowflake).toInt()
            }
            TorBridgeMode.OBFS4 -> {
                controller.start(IPtProxy.Obfs4, "")
                controller.port(IPtProxy.Obfs4).toInt()
            }
            TorBridgeMode.NONE -> -1
        }
    }

    private fun writeTorrc(bridgeMode: TorBridgeMode, ptPort: Int, customBridgeLine: String) {
        val torrcFile = TorService.getTorrc(context)
        torrcFile.parentFile?.mkdirs()
        val cfg = buildString {
            appendLine("SocksPort auto")
            appendLine("HTTPTunnelPort auto")
            appendLine("AvoidDiskWrites 1")
            appendLine("SafeSocks 1")
            appendLine("ClientOnly 1")
            if (bridgeMode == TorBridgeMode.SNOWFLAKE && ptPort > 0) {
                appendLine("UseBridges 1")
                appendLine("ClientTransportPlugin snowflake socks5 127.0.0.1:$ptPort")
                appendLine("Bridge snowflake 192.0.2.3:80 2B280B23E1107BB62ABFC40DDCC8824814F80A72 fingerprint=2B280B23E1107BB62ABFC40DDCC8824814F80A72 url=https://snowflake-broker.torproject.net.global.prod.fastly.net/ front=github.githubassets.com")
            } else if (bridgeMode == TorBridgeMode.OBFS4 && ptPort > 0 && customBridgeLine.isNotBlank()) {
                appendLine("UseBridges 1")
                appendLine("ClientTransportPlugin obfs4 socks5 127.0.0.1:$ptPort")
                customBridgeLine.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { line ->
                        if (line.startsWith("Bridge ", ignoreCase = true)) appendLine(line)
                        else appendLine("Bridge $line")
                    }
            }
        }
        torrcFile.writeText(cfg)
    }

    private fun readBootstrapAndNotify() {
        val svc = torService ?: return
        val info = runCatching { svc.getInfo("status/bootstrap-phase") }.getOrNull().orEmpty()
        val pct = Regex("PROGRESS=(\\d+)").find(info)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return
        val summary = Regex("SUMMARY=\"([^\"]+)\"").find(info)?.groupValues?.getOrNull(1) ?: "bootstrapping..."
        onProgressCallback?.invoke(
            TorRuntimeSnapshot(
                running = true,
                bootstrapPct = pct,
                httpPort = runCatching { svc.httpTunnelPort }.getOrDefault(-1),
                socksPort = runCatching { svc.socksPort }.getOrDefault(-1),
                summary = summary
            )
        )
    }

    private fun startKeepPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                delay(5_000L)
                readBootstrapAndNotify()
            }
        }
    }

    private fun registerStatusReceiver() {
        if (statusReceiverRegistered) return
        val filter = IntentFilter(TorService.ACTION_STATUS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(statusReceiver, filter)
        }
        statusReceiverRegistered = true
    }

    private fun unregisterStatusReceiver() {
        if (!statusReceiverRegistered) return
        runCatching { context.unregisterReceiver(statusReceiver) }
        statusReceiverRegistered = false
    }
}
