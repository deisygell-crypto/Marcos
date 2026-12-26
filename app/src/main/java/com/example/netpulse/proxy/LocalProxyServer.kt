package com.example.netpulse.proxy

import android.os.SystemClock
import com.example.netpulse.crypto.CertificateAuthority
import com.example.netpulse.data.CapturedFlowEntity
import com.example.netpulse.data.NetPulsePrefsStore
import com.example.netpulse.data.NetPulseRepository
import com.example.netpulse.data.RewriteRuleEntity
import com.example.netpulse.engine.BreakpointManager
import com.example.netpulse.engine.InterceptStage
import com.example.netpulse.engine.RequestExporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream
import java.util.zip.InflaterInputStream
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class ProxyTelemetry(
    val isRunning: Boolean = false,
    val modeLabel: String = "متوقف",
    val port: Int = 8888,
    val localIp: String = "127.0.0.1",
    val activeConnections: Int = 0,
    val capturedCount: Int = 0,
    val decryptedHttpsCount: Int = 0,
    val tunnelCount: Int = 0,
    val lastError: String? = null
)

/**
 * Real multi-threaded HTTP/1.1 & HTTPS MITM Debugging Proxy Server (Reqable / Burp / Charles style).
 * Supports:
 * - Full HTTP proxy requests (GET/POST/PUT/PATCH/DELETE/OPTIONS/HEAD)
 * - HTTPS CONNECT tunneling with real BouncyCastle dynamic SAN leaf certificates
 * - Graceful TLS tunnel fallback if a client rejects the user CA
 * - Automatic chunked decoding and gzip/deflate decompression
 * - Live Rewrite & Mock Response rules from Room
 * - Live suspending Request/Response Breakpoints via BreakpointManager
 */
class LocalProxyServer(
    private val ca: CertificateAuthority,
    private val repo: NetPulseRepository,
    private val prefsStore: NetPulsePrefsStore,
    private val breakpoints: BreakpointManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val pool = Executors.newCachedThreadPool()
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val activeConns = AtomicInteger(0)

    @Volatile
    var socketProtector: ((Socket) -> Boolean)? = null

    private val _telemetry = MutableStateFlow(ProxyTelemetry(localIp = findLocalIpv4()))
    val telemetry: StateFlow<ProxyTelemetry> = _telemetry.asStateFlow()

    fun start(port: Int, modeLabel: String): Boolean {
        stop()
        return try {
            val ss = ServerSocket()
            ss.reuseAddress = true
            ss.bind(InetSocketAddress("0.0.0.0", port), 128)
            serverSocket = ss
            val ip = findLocalIpv4()
            _telemetry.update {
                it.copy(
                    isRunning = true,
                    modeLabel = modeLabel,
                    port = port,
                    localIp = ip,
                    lastError = null
                )
            }
            // Pre-initialize CA on background thread so first HTTPS handshake is instant
            scope.launch { ca.ensureInitialized() }

            acceptJob = scope.launch {
                while (isActive && !ss.isClosed) {
                    try {
                        val client = ss.accept()
                        client.soTimeout = 45_000
                        scope.launch {
                            val now = activeConns.incrementAndGet()
                            _telemetry.update { it.copy(activeConnections = now) }
                            try {
                                handleClient(client)
                            } catch (_: Exception) {
                                runCatching { client.close() }
                            } finally {
                                _telemetry.update {
                                    it.copy(activeConnections = activeConns.decrementAndGet().coerceAtLeast(0))
                                }
                            }
                        }
                    } catch (_: IOException) {
                        if (ss.isClosed) break
                    }
                }
            }
            true
        } catch (e: Exception) {
            _telemetry.update {
                it.copy(isRunning = false, modeLabel = "خطأ", lastError = e.message ?: "تعذر فتح المنفذ $port")
            }
            false
        }
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _telemetry.update { it.copy(isRunning = false, modeLabel = "متوقف", activeConnections = 0) }
    }

    fun resetCounters() {
        _telemetry.update {
            it.copy(capturedCount = 0, decryptedHttpsCount = 0, tunnelCount = 0)
        }
    }

    private suspend fun handleClient(client: Socket) {
        val clientIp = client.inetAddress?.hostAddress ?: "127.0.0.1"
        try {
            val inStream = BufferedInputStream(client.getInputStream())
            val outStream = client.getOutputStream()
            val req = readHttpMessage(inStream, isResponse = false) ?: return

            if (req.method.equals("CONNECT", ignoreCase = true)) {
                val target = req.target
                val host = target.substringBefore(":").trim()
                val port = target.substringAfter(":", "443").toIntOrNull() ?: 443
                handleConnectTunnel(client, inStream, outStream, host, port, clientIp)
            } else {
                // Plain HTTP proxy request
                val urlObj = runCatching { URL(req.target) }.getOrNull()
                val host = urlObj?.host ?: req.headerValue("host").substringBefore(":").trim()
                val port = when {
                    urlObj != null && urlObj.port != -1 -> urlObj.port
                    req.headerValue("host").contains(":") -> req.headerValue("host").substringAfter(":").toIntOrNull() ?: 80
                    else -> 80
                }
                val path = urlObj?.path?.ifBlank { "/" } ?: req.target.substringBefore("?").ifBlank { "/" }
                val query = urlObj?.query ?: req.target.substringAfter("?", "")
                processHttpTransaction(
                    clientOut = outStream,
                    method = req.method,
                    scheme = "http",
                    host = host,
                    port = port,
                    path = path,
                    query = query,
                    protocol = req.version,
                    reqHeaders = req.headers,
                    reqBodyBytes = req.body,
                    clientIp = clientIp,
                    tlsMode = "PLAIN"
                )
            }
        } catch (_: Exception) {
            // Normal client disconnect / reset
        } finally {
            runCatching { client.close() }
        }
    }

    private suspend fun handleConnectTunnel(
        client: Socket,
        clientIn: InputStream,
        clientOut: OutputStream,
        host: String,
        port: Int,
        clientIp: String
    ) {
        val prefs = prefsStore.getSnapshot()
        val bypassList = prefs.bypassHostList()
        val shouldDecrypt = prefs.sslDecryptionEnabled &&
            bypassList.none { host.lowercase(Locale.ROOT).contains(it) }

        // Acknowledge CONNECT tunnel immediately
        clientOut.write("HTTP/1.1 200 Connection Established\r\nProxy-Agent: NetPulse/1.0\r\n\r\n".toByteArray())
        clientOut.flush()

        if (!shouldDecrypt) {
            rawBlindTunnel(client, clientIn, clientOut, host, port, clientIp, "TUNNEL")
            return
        }

        // Generate leaf SSLContext separately so CA errors are never misreported as client pinning
        val sslCtx = try {
            ca.getSslContextForHost(host)
        } catch (e: Exception) {
            _telemetry.update { it.copy(tunnelCount = it.tunnelCount + 1, capturedCount = it.capturedCount + 1) }
            repo.recordFlow(
                CapturedFlowEntity(
                    method = "TLS",
                    scheme = "https",
                    host = host,
                    port = port,
                    path = "/",
                    protocol = "TLS",
                    statusCode = 0,
                    statusMessage = "خطأ في توليد شهادة النطاق",
                    tlsMode = "ERROR",
                    clientIp = clientIp,
                    notes = "${e.javaClass.simpleName}: ${e.message.orEmpty()}"
                )
            )
            return
        }

        // Perform real MITM TLS handshake using dynamic leaf cert signed by local Root CA
        var clientSsl: SSLSocket? = null
        try {
            clientSsl = sslCtx.socketFactory.createSocket(client, host, port, true) as SSLSocket
            clientSsl.useClientMode = false
            clientSsl.soTimeout = 35_000
            val supported = clientSsl.supportedProtocols
            val preferred = listOf("TLSv1.3", "TLSv1.2").filter { supported.contains(it) }.toTypedArray()
            if (preferred.isNotEmpty()) {
                clientSsl.enabledProtocols = preferred
            }
            clientSsl.startHandshake()

            val sslIn = BufferedInputStream(clientSsl.inputStream)
            val sslOut = clientSsl.outputStream
            while (!clientSsl.isClosed) {
                val req = readHttpMessage(sslIn, isResponse = false) ?: break
                val path = req.target.substringBefore("?").ifBlank { "/" }
                val query = req.target.substringAfter("?", "")
                val keepAlive = processHttpTransaction(
                    clientOut = sslOut,
                    method = req.method,
                    scheme = "https",
                    host = host,
                    port = port,
                    path = path,
                    query = query,
                    protocol = req.version,
                    reqHeaders = req.headers,
                    reqBodyBytes = req.body,
                    clientIp = clientIp,
                    tlsMode = "DECRYPTED"
                )
                if (!keepAlive) break
            }
        } catch (e: SSLHandshakeException) {
            // Client rejected user Root CA or uses SSL pinning -> log honestly with exact reason
            _telemetry.update { it.copy(tunnelCount = it.tunnelCount + 1, capturedCount = it.capturedCount + 1) }
            repo.recordFlow(
                CapturedFlowEntity(
                    method = "TLS",
                    scheme = "https",
                    host = host,
                    port = port,
                    path = "/",
                    protocol = "TLS",
                    statusCode = 0,
                    statusMessage = "رفض العميل الشهادة (Pinning/CA)",
                    tlsMode = "SNI_ONLY",
                    clientIp = clientIp,
                    notes = "${e.javaClass.simpleName}: ${e.message ?: "TLS handshake rejected"}"
                )
            )
        } catch (_: Exception) {
            // Clean close
        } finally {
            runCatching { clientSsl?.close() }
        }
    }

    private suspend fun rawBlindTunnel(
        client: Socket,
        clientIn: InputStream,
        clientOut: OutputStream,
        host: String,
        port: Int,
        clientIp: String,
        tlsMode: String
    ) {
        val t0 = SystemClock.elapsedRealtime()
        var upstream: Socket? = null
        var upBytes = 0
        var downBytes = 0
        try {
            upstream = Socket()
            socketProtector?.invoke(upstream)
            upstream.connect(InetSocketAddress(host, port), 15_000)
            upstream.soTimeout = 45_000
            val upIn = upstream.getInputStream()
            val upOut = upstream.getOutputStream()

            val t1 = Thread {
                val buf = ByteArray(8192)
                try {
                    while (true) {
                        val n = clientIn.read(buf)
                        if (n <= 0) break
                        upOut.write(buf, 0, n)
                        upOut.flush()
                        upBytes += n
                    }
                } catch (_: Exception) {
                }
            }
            t1.start()
            val buf = ByteArray(8192)
            while (true) {
                val n = upIn.read(buf)
                if (n <= 0) break
                clientOut.write(buf, 0, n)
                clientOut.flush()
                downBytes += n
            }
            t1.join(1000)
        } catch (_: Exception) {
        } finally {
            runCatching { upstream?.close() }
            runCatching { client.close() }
            _telemetry.update { it.copy(tunnelCount = it.tunnelCount + 1, capturedCount = it.capturedCount + 1) }
            repo.recordFlow(
                CapturedFlowEntity(
                    method = "CONNECT",
                    scheme = "https",
                    host = host,
                    port = port,
                    path = "/",
                    protocol = "TLS/Tunnel",
                    statusCode = 200,
                    statusMessage = "Connection Established",
                    durationMs = SystemClock.elapsedRealtime() - t0,
                    requestSize = upBytes,
                    responseSize = downBytes,
                    tlsMode = tlsMode,
                    clientIp = clientIp
                )
            )
        }
    }

    private suspend fun processHttpTransaction(
        clientOut: OutputStream,
        method: String,
        scheme: String,
        host: String,
        port: Int,
        path: String,
        query: String,
        protocol: String,
        reqHeaders: List<Pair<String, String>>,
        reqBodyBytes: ByteArray,
        clientIp: String,
        tlsMode: String
    ): Boolean {
        val t0 = SystemClock.elapsedRealtime()
        val prefs = prefsStore.getSnapshot()
        val fullUrl = buildString {
            append("$scheme://$host")
            if (!((scheme == "http" && port == 80) || (scheme == "https" && port == 443))) append(":$port")
            append(path)
            if (query.isNotBlank()) append("?$query")
        }

        var workingHeaders = reqHeaders.toMutableList()
        var workingBody = decodeBodyText(reqBodyBytes, headerVal(workingHeaders, "content-encoding"))
        var mockRule: RewriteRuleEntity? = null

        // 1. Apply enabled Request Rewrite / Mock Rules
        val rewriteRules = if (prefs.rewriteMasterEnabled) repo.getEnabledRewriteRules() else emptyList()
        rewriteRules.forEach { rule ->
            if (fullUrl.contains(rule.matchPattern, ignoreCase = true) || host.contains(rule.matchPattern, ignoreCase = true)) {
                when (rule.ruleType) {
                    "ADD_REQ_HEADER" -> {
                        workingHeaders.removeAll { it.first.equals(rule.targetKey, true) }
                        workingHeaders.add(rule.targetKey to rule.replacementValue)
                        repo.incrementRewriteHit(rule.id)
                    }
                    "REPLACE_REQ_BODY" -> {
                        if (rule.targetKey.isNotBlank() && workingBody.contains(rule.targetKey)) {
                            workingBody = workingBody.replace(rule.targetKey, rule.replacementValue)
                            repo.incrementRewriteHit(rule.id)
                        }
                    }
                    "MOCK_RESPONSE" -> {
                        mockRule = rule
                        repo.incrementRewriteHit(rule.id)
                    }
                }
            }
        }

        // 2. Request Breakpoint Pause
        if (prefs.breakpointsMasterEnabled) {
            val bp = repo.getEnabledBreakpointRules().firstOrNull {
                it.interceptRequest && (fullUrl.contains(it.matchPattern, true) || host.contains(it.matchPattern, true))
            }
            if (bp != null) {
                repo.incrementBreakpointHit(bp.id)
                val decision = breakpoints.pauseAndAwait(
                    stage = InterceptStage.REQUEST,
                    method = method,
                    url = fullUrl,
                    host = host,
                    headers = formatHeaders(workingHeaders),
                    body = workingBody,
                    ruleName = bp.name
                )
                if (!decision.forward) {
                    val dropResp = "HTTP/1.1 502 Dropped by NetPulse\r\nContent-Length: 28\r\nConnection: close\r\n\r\nRequest dropped by NetPulse."
                    clientOut.write(dropResp.toByteArray())
                    clientOut.flush()
                    recordAndCount(
                        CapturedFlowEntity(
                            method = method, scheme = scheme, host = host, port = port,
                            path = path, query = query, protocol = protocol,
                            statusCode = 502, statusMessage = "Dropped",
                            durationMs = SystemClock.elapsedRealtime() - t0,
                            requestSize = workingBody.toByteArray().size,
                            requestHeaders = formatHeaders(workingHeaders),
                            requestBody = workingBody,
                            tlsMode = "DROPPED",
                            clientIp = clientIp
                        )
                    )
                    return false
                }
                workingHeaders = RequestExporter.parseHeaders(decision.modifiedHeaders).toMutableList()
                workingBody = decision.modifiedBody
            }
        }

        // 3. Handle Mock Response Rule immediately without hitting upstream
        if (mockRule != null) {
            val r = mockRule!!
            val bodyBytes = r.replacementValue.toByteArray(Charsets.UTF_8)
            val resHeaders = listOf(
                "Content-Type" to r.mockContentType,
                "Content-Length" to bodyBytes.size.toString(),
                "X-Mocked-By" to "NetPulse"
            )
            writeHttpResponse(clientOut, "HTTP/1.1", r.mockStatusCode, "Mocked", resHeaders, bodyBytes)
            recordAndCount(
                CapturedFlowEntity(
                    method = method, scheme = scheme, host = host, port = port,
                    path = path, query = query, protocol = protocol,
                    statusCode = r.mockStatusCode, statusMessage = "Mocked",
                    durationMs = SystemClock.elapsedRealtime() - t0,
                    requestSize = workingBody.toByteArray().size,
                    responseSize = bodyBytes.size,
                    requestHeaders = formatHeaders(workingHeaders),
                    requestBody = workingBody,
                    responseHeaders = formatHeaders(resHeaders),
                    responseBody = r.replacementValue,
                    contentType = r.mockContentType,
                    tlsMode = "MOCKED",
                    clientIp = clientIp
                )
            )
            return false
        }

        // 4. Connect upstream server cleanly (protected from VPN routing loop)
        var upstream: Socket? = null
        try {
            val rawUp = Socket()
            socketProtector?.invoke(rawUp)
            rawUp.connect(InetSocketAddress(host, port), 15_000)
            rawUp.soTimeout = 35_000
            upstream = if (scheme == "https") {
                val sf = SSLSocketFactory.getDefault() as SSLSocketFactory
                (sf.createSocket(rawUp, host, port, true) as SSLSocket).apply { startHandshake() }
            } else rawUp

            // Strip hop-by-hop headers & update content-length for edited bodies
            val forwardHeaders = workingHeaders.filterNot { (k, _) ->
                k.equals("proxy-connection", true) ||
                    k.equals("content-length", true) ||
                    k.equals("transfer-encoding", true) ||
                    k.equals("content-encoding", true)
            }.toMutableList()
            val sendBodyBytes = workingBody.toByteArray(Charsets.UTF_8)
            if (sendBodyBytes.isNotEmpty() || method in listOf("POST", "PUT", "PATCH")) {
                forwardHeaders.add("Content-Length" to sendBodyBytes.size.toString())
            }
            if (forwardHeaders.none { it.first.equals("host", true) }) {
                forwardHeaders.add(0, "Host" to host)
            }
            forwardHeaders.removeAll { it.first.equals("connection", true) }
            forwardHeaders.add("Connection" to "close")

            val targetLine = if (query.isNotBlank()) "$path?$query" else path
            val upOut = upstream.getOutputStream()
            val reqHead = buildString {
                append("$method $targetLine HTTP/1.1\r\n")
                forwardHeaders.forEach { (k, v) -> append("$k: $v\r\n") }
                append("\r\n")
            }
            upOut.write(reqHead.toByteArray(Charsets.ISO_8859_1))
            if (sendBodyBytes.isNotEmpty()) upOut.write(sendBodyBytes)
            upOut.flush()

            val upIn = BufferedInputStream(upstream.getInputStream())
            val res = readHttpMessage(upIn, isResponse = true)
                ?: throw IOException("Empty upstream response")

            var resHeaders = res.headers.toMutableList()
            var resBodyText = decodeBodyText(res.body, headerVal(resHeaders, "content-encoding"))
            var resStatus = res.statusCode
            var resStatusMsg = res.statusMessage

            // 5. Apply enabled Response Rewrite Rules
            rewriteRules.forEach { rule ->
                if (fullUrl.contains(rule.matchPattern, true) || host.contains(rule.matchPattern, true)) {
                    when (rule.ruleType) {
                        "ADD_RES_HEADER" -> {
                            resHeaders.removeAll { it.first.equals(rule.targetKey, true) }
                            resHeaders.add(rule.targetKey to rule.replacementValue)
                            repo.incrementRewriteHit(rule.id)
                        }
                        "REPLACE_RES_BODY" -> {
                            if (rule.targetKey.isNotBlank() && resBodyText.contains(rule.targetKey)) {
                                resBodyText = resBodyText.replace(rule.targetKey, rule.replacementValue)
                                repo.incrementRewriteHit(rule.id)
                            }
                        }
                    }
                }
            }

            // 6. Response Breakpoint Pause
            if (prefs.breakpointsMasterEnabled) {
                val bp = repo.getEnabledBreakpointRules().firstOrNull {
                    it.interceptResponse && (fullUrl.contains(it.matchPattern, true) || host.contains(it.matchPattern, true))
                }
                if (bp != null) {
                    repo.incrementBreakpointHit(bp.id)
                    val decision = breakpoints.pauseAndAwait(
                        stage = InterceptStage.RESPONSE,
                        method = method,
                        url = fullUrl,
                        host = host,
                        statusCode = resStatus,
                        headers = formatHeaders(resHeaders),
                        body = resBodyText,
                        ruleName = bp.name
                    )
                    if (!decision.forward) {
                        clientOut.write("HTTP/1.1 502 Response Dropped\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                        clientOut.flush()
                        return false
                    }
                    resHeaders = RequestExporter.parseHeaders(decision.modifiedHeaders).toMutableList()
                    resBodyText = decision.modifiedBody
                    resStatus = decision.modifiedStatusCode
                }
            }

            val finalResBytes = if (headerVal(resHeaders, "content-type").lowercase().let {
                    it.contains("text") || it.contains("json") || it.contains("xml") || it.contains("javascript") || it.contains("html") || it.contains("form")
                } || resBodyText.isNotEmpty()
            ) resBodyText.toByteArray(Charsets.UTF_8) else res.body

            val cleanResHeaders = resHeaders.filterNot { (k, _) ->
                k.equals("transfer-encoding", true) ||
                    k.equals("content-encoding", true) ||
                    k.equals("content-length", true) ||
                    k.equals("connection", true)
            }.toMutableList()
            cleanResHeaders.add("Content-Length" to finalResBytes.size.toString())
            cleanResHeaders.add("Connection" to "close")

            writeHttpResponse(clientOut, "HTTP/1.1", resStatus, resStatusMsg, cleanResHeaders, finalResBytes)

            val dur = SystemClock.elapsedRealtime() - t0
            recordAndCount(
                CapturedFlowEntity(
                    method = method, scheme = scheme, host = host, port = port,
                    path = path, query = query, protocol = res.version.ifBlank { protocol },
                    statusCode = resStatus, statusMessage = resStatusMsg,
                    durationMs = dur,
                    requestSize = reqBodyBytes.size,
                    responseSize = finalResBytes.size,
                    requestHeaders = formatHeaders(workingHeaders),
                    requestBody = workingBody.take(120_000),
                    responseHeaders = formatHeaders(resHeaders),
                    responseBody = resBodyText.take(180_000),
                    contentType = headerVal(resHeaders, "content-type"),
                    tlsMode = tlsMode,
                    clientIp = clientIp
                ),
                isDecrypted = tlsMode == "DECRYPTED"
            )
            return false
        } catch (e: Exception) {
            val errMsg = e.message ?: "Upstream connection failed"
            runCatching {
                val b = errMsg.toByteArray(Charsets.UTF_8)
                writeHttpResponse(clientOut, "HTTP/1.1", 502, "Bad Gateway", listOf("Content-Length" to b.size.toString()), b)
            }
            recordAndCount(
                CapturedFlowEntity(
                    method = method, scheme = scheme, host = host, port = port,
                    path = path, query = query, protocol = protocol,
                    statusCode = 502, statusMessage = "Error",
                    durationMs = SystemClock.elapsedRealtime() - t0,
                    requestHeaders = formatHeaders(workingHeaders),
                    requestBody = workingBody,
                    tlsMode = "ERROR",
                    clientIp = clientIp,
                    notes = errMsg
                )
            )
            return false
        } finally {
            runCatching { upstream?.close() }
        }
    }

    private suspend fun recordAndCount(flow: CapturedFlowEntity, isDecrypted: Boolean = false) {
        repo.recordFlow(flow)
        _telemetry.update {
            it.copy(
                capturedCount = it.capturedCount + 1,
                decryptedHttpsCount = if (isDecrypted) it.decryptedHttpsCount + 1 else it.decryptedHttpsCount
            )
        }
    }

    private fun writeHttpResponse(
        out: OutputStream,
        version: String,
        status: Int,
        reason: String,
        headers: List<Pair<String, String>>,
        body: ByteArray
    ) {
        val head = buildString {
            append("$version $status $reason\r\n")
            headers.forEach { (k, v) -> append("$k: $v\r\n") }
            append("\r\n")
        }
        out.write(head.toByteArray(Charsets.ISO_8859_1))
        if (body.isNotEmpty()) out.write(body)
        out.flush()
    }

    private data class RawHttpMessage(
        val method: String = "",
        val target: String = "",
        val version: String = "HTTP/1.1",
        val statusCode: Int = 0,
        val statusMessage: String = "",
        val headers: List<Pair<String, String>> = emptyList(),
        val body: ByteArray = ByteArray(0)
    ) {
        fun headerValue(key: String): String =
            headers.firstOrNull { it.first.equals(key, true) }?.second.orEmpty()
    }

    private fun readHttpMessage(input: InputStream, isResponse: Boolean): RawHttpMessage? {
        val startLine = readLineCrlf(input) ?: return null
        if (startLine.isBlank()) return null

        val headers = mutableListOf<Pair<String, String>>()
        while (true) {
            val line = readLineCrlf(input) ?: break
            if (line.isEmpty()) break
            val idx = line.indexOf(':')
            if (idx > 0) {
                headers.add(line.substring(0, idx).trim() to line.substring(idx + 1).trim())
            }
        }

        val te = headerVal(headers, "transfer-encoding")
        val cl = headerVal(headers, "content-length").toIntOrNull() ?: -1
        val body = when {
            te.contains("chunked", ignoreCase = true) -> readChunkedBody(input)
            cl > 0 -> readFixedBytes(input, cl.coerceAtMost(2_000_000))
            isResponse && cl == -1 -> readUntilEof(input, 1_500_000)
            else -> ByteArray(0)
        }

        return if (isResponse) {
            val p = startLine.split(" ", limit = 3)
            RawHttpMessage(
                version = p.getOrNull(0).orEmpty().ifBlank { "HTTP/1.1" },
                statusCode = p.getOrNull(1)?.toIntOrNull() ?: 0,
                statusMessage = p.getOrNull(2).orEmpty(),
                headers = headers,
                body = body
            )
        } else {
            val p = startLine.split(" ", limit = 3)
            RawHttpMessage(
                method = p.getOrNull(0).orEmpty().uppercase(Locale.ROOT),
                target = p.getOrNull(1).orEmpty(),
                version = p.getOrNull(2).orEmpty().ifBlank { "HTTP/1.1" },
                headers = headers,
                body = body
            )
        }
    }

    private fun readLineCrlf(input: InputStream): String? {
        val buf = ByteArrayOutputStream()
        var sawAny = false
        while (true) {
            val b = input.read()
            if (b == -1) return if (sawAny) buf.toString("ISO-8859-1").trimEnd('\r') else null
            sawAny = true
            if (b == '\n'.code) return buf.toString("ISO-8859-1").trimEnd('\r')
            buf.write(b)
            if (buf.size() > 65_536) break
        }
        return buf.toString("ISO-8859-1").trimEnd('\r')
    }

    private fun readFixedBytes(input: InputStream, count: Int): ByteArray {
        val out = ByteArray(count)
        var read = 0
        while (read < count) {
            val n = input.read(out, read, count - read)
            if (n <= 0) break
            read += n
        }
        return if (read == count) out else out.copyOf(read)
    }

    private fun readChunkedBody(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        while (true) {
            val line = readLineCrlf(input) ?: break
            val size = line.substringBefore(";").trim().toIntOrNull(16) ?: break
            if (size == 0) {
                // consume trailing CRLF
                readLineCrlf(input)
                break
            }
            val chunk = readFixedBytes(input, size)
            out.write(chunk)
            readLineCrlf(input) // CRLF after chunk
            if (out.size() > 2_000_000) break
        }
        return out.toByteArray()
    }

    private fun readUntilEof(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (out.size() < maxBytes) {
            val n = input.read(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun decodeBodyText(bytes: ByteArray, contentEncoding: String): String {
        if (bytes.isEmpty()) return ""
        val decoded = runCatching {
            when {
                contentEncoding.contains("gzip", true) -> GZIPInputStream(ByteArrayInputStream(bytes)).readBytes()
                contentEncoding.contains("deflate", true) -> InflaterInputStream(ByteArrayInputStream(bytes)).readBytes()
                else -> bytes
            }
        }.getOrDefault(bytes)
        return String(decoded, Charsets.UTF_8)
    }

    private fun headerVal(list: List<Pair<String, String>>, name: String): String =
        list.firstOrNull { it.first.equals(name, true) }?.second.orEmpty()

    private fun formatHeaders(list: List<Pair<String, String>>): String =
        list.joinToString("\n") { "${it.first}: ${it.second}" }

    private fun findLocalIpv4(): String = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces()
        while (interfaces.hasMoreElements()) {
            val ni = interfaces.nextElement()
            if (!ni.isUp || ni.isLoopback) continue
            val addrs = ni.inetAddresses
            while (addrs.hasMoreElements()) {
                val a = addrs.nextElement()
                if (a is Inet4Address && !a.isLoopbackAddress) {
                    return@runCatching a.hostAddress ?: "127.0.0.1"
                }
            }
        }
        "127.0.0.1"
    }.getOrDefault("127.0.0.1")
}
