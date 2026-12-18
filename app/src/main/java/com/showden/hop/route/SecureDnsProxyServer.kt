package com.showden.hop.route

import com.showden.hop.data.prefs.DnsPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.dnsoverhttps.DnsOverHttps
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ServerSocket
import java.net.Socket
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Local loopback HTTP/CONNECT proxy that resolves every remote hostname strictly via OkHttp DnsOverHttps
 * and tunnels TCP sockets directly to the resolved IP without inspecting or decrypting HTTPS traffic.
 */
class SecureDnsProxyServer {

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val running = AtomicBoolean(false)
    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var port: Int = -1
        private set

    @Volatile
    private var dohClient: DnsOverHttps? = null

    fun start(preset: DnsPreset): Int {
        stop()
        val bootstrapClient = OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.RESTRICTED_TLS, ConnectionSpec.MODERN_TLS))
            .proxy(Proxy.NO_PROXY)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        val bootstrapInet = preset.bootstrapIps.mapNotNull { ip ->
            runCatching { InetAddress.getByName(ip) }.getOrNull()
        }
        dohClient = DnsOverHttps.Builder()
            .client(bootstrapClient)
            .url(preset.dohUrl.toHttpUrl())
            .bootstrapDnsHosts(bootstrapInet)
            .includeIPv6(true)
            .build()

        val socket = ServerSocket(0, 64, InetAddress.getByName("127.0.0.1"))
        serverSocket = socket
        port = socket.localPort
        running.set(true)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        acceptJob = scope.launch {
            while (running.get() && isActive) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                launch { handleClient(client) }
            }
        }
        return port
    }

    fun stop() {
        running.set(false)
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        port = -1
    }

    suspend fun verifyProxyConnectivity(): Result<String> = withContext(Dispatchers.IO) {
        val currentPort = port
        if (currentPort <= 0 || !running.get()) {
            return@withContext Result.failure(IllegalStateException("Secure DNS local proxy not running"))
        }
        runCatching {
            val client = OkHttpClient.Builder()
                .proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", currentPort)))
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url("https://example.com/")
                .head()
                .header("User-Agent", "HOP-RouteCheck/4.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code >= 500) error("DNS proxy test returned HTTP ${resp.code}")
                "HTTP ${resp.code} via DoH"
            }
        }
    }

    private suspend fun handleClient(client: Socket) {
        client.soTimeout = 30_000
        var remote: Socket? = null
        try {
            val input = BufferedInputStream(client.getInputStream())
            val output = client.getOutputStream()
            val headerBlock = readHeaderLines(input)
            if (headerBlock.isEmpty()) return

            val requestLine = headerBlock.first()
            val parts = requestLine.split(" ")
            if (parts.size < 3) {
                output.write("HTTP/1.1 400 Bad Request\r\n\r\n".toByteArray())
                return
            }

            val method = parts[0].uppercase()
            val target = parts[1]
            val version = parts[2]

            if (method == "CONNECT") {
                val host = target.substringBeforeLast(":")
                val targetPort = target.substringAfterLast(":", "443").toIntOrNull() ?: 443
                if (host.isBlank() || targetPort !in 1..65535) {
                    output.write("HTTP/1.1 400 Bad Request\r\n\r\n".toByteArray())
                    output.flush()
                    return
                }
                remote = connectViaDoh(host, targetPort)
                if (remote == null) {
                    output.write("HTTP/1.1 502 Bad Gateway\r\n\r\n".toByteArray())
                    output.flush()
                    return
                }
                output.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                output.flush()
                relayBidirectional(client, remote, input, output)
            } else {
                val parsedUri = runCatching { URI(target) }.getOrNull()
                val hostHeader = headerBlock.drop(1)
                    .firstOrNull { it.startsWith("Host:", ignoreCase = true) }
                    ?.substringAfter(":")?.trim()
                val host = parsedUri?.host ?: hostHeader?.substringBefore(":")
                val targetPort = when {
                    parsedUri != null && parsedUri.port > 0 -> parsedUri.port
                    hostHeader != null && hostHeader.contains(":") ->
                        hostHeader.substringAfterLast(":").toIntOrNull() ?: 80
                    else -> 80
                }
                if (host.isNullOrBlank() || targetPort !in 1..65535) {
                    output.write("HTTP/1.1 400 Bad Request\r\n\r\n".toByteArray())
                    return
                }
                remote = connectViaDoh(host, targetPort)
                if (remote == null) {
                    output.write("HTTP/1.1 502 Bad Gateway\r\n\r\n".toByteArray())
                    output.flush()
                    return
                }
                val pathAndQuery = buildString {
                    val path = parsedUri?.rawPath?.ifEmpty { "/" } ?: target
                    append(path)
                    if (!parsedUri?.rawQuery.isNullOrBlank()) {
                        append("?").append(parsedUri?.rawQuery)
                    }
                }
                val rebuilt = buildString {
                    append("$method $pathAndQuery $version\r\n")
                    for (h in headerBlock.drop(1)) {
                        val lower = h.lowercase()
                        if (!lower.startsWith("proxy-connection:") && !lower.startsWith("proxy-authorization:")) {
                            append(h).append("\r\n")
                        }
                    }
                    append("Connection: close\r\n\r\n")
                }
                remote.getOutputStream().write(rebuilt.toByteArray(Charsets.ISO_8859_1))
                remote.getOutputStream().flush()
                relayBidirectional(client, remote, input, output)
            }
        } catch (_: Exception) {
            // Socket closed cleanly in finally
        } finally {
            runCatching { remote?.close() }
            runCatching { client.close() }
        }
    }

    private fun connectViaDoh(host: String, targetPort: Int): Socket? {
        val doh = dohClient ?: return null
        val addresses = runCatching {
            // If host is already a literal IPv4/IPv6 address, use directly without DoH lookup
            if (host.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$")) || host.contains(":")) {
                listOf(InetAddress.getByName(host))
            } else {
                doh.lookup(host)
            }
        }.getOrNull().orEmpty()

        for (addr in addresses) {
            val s = Socket()
            val ok = runCatching {
                s.connect(InetSocketAddress(addr, targetPort), 10_000)
                s.soTimeout = 60_000
                true
            }.getOrDefault(false)
            if (ok) return s
            runCatching { s.close() }
        }
        return null
    }

    private suspend fun relayBidirectional(
        client: Socket,
        remote: Socket,
        clientIn: InputStream,
        clientOut: OutputStream
    ) = coroutineScope {
        val remoteIn = remote.getInputStream()
        val remoteOut = remote.getOutputStream()

        val upstream = launch(Dispatchers.IO) {
            runCatching { pipe(clientIn, remoteOut) }
            runCatching { remote.shutdownOutput() }
        }
        val downstream = launch(Dispatchers.IO) {
            runCatching { pipe(remoteIn, clientOut) }
            runCatching { client.shutdownOutput() }
        }

        joinAll(upstream, downstream)
    }

    private fun pipe(input: InputStream, output: OutputStream) {
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n == -1) break
            output.write(buf, 0, n)
            output.flush()
        }
    }

    private fun readHeaderLines(input: BufferedInputStream): List<String> {
        val lines = ArrayList<String>()
        val baos = ByteArrayOutputStream()
        var prev = -1
        while (true) {
            val b = input.read()
            if (b == -1) break
            if (b == '\n'.code) {
                val raw = baos.toByteArray()
                val str = String(raw, Charsets.ISO_8859_1).trimEnd('\r')
                baos.reset()
                if (str.isEmpty()) break
                lines.add(str)
                if (lines.size > 128) break
            } else {
                baos.write(b)
                if (baos.size() > 16 * 1024) break
            }
            prev = b
        }
        if (prev == -1 && baos.size() == 0 && lines.isEmpty()) return emptyList()
        return lines
    }
}
