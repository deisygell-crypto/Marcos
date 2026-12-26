package com.example.netpulse.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ProxyInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.NetPulseApp
import com.example.R
import com.example.netpulse.data.CapturedFlowEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.net.InetSocketAddress

/**
 * Rootless VpnService Capture Engine:
 * - Supports ALL apps OR per-app allowlist (`addAllowedApplication`).
 * - Always excludes NetPulse itself so proxy upstream calls never loop.
 * - On Android 10+ (API 29+), binds `ProxyInfo.buildDirectProxy("127.0.0.1", port)` directly
 *   to the VPN interface so HTTP/HTTPS traffic from proxy-aware apps routes seamlessly into
 *   LocalProxyServer WITHOUT breaking connectivity for non-HTTP TCP apps.
 * - Uses socket protection (`protect(socket)`) for all outbound proxy connections.
 */
class NetPulseVpnService : VpnService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var readerJob: Job? = null
    private var telJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as NetPulseApp
        if (intent?.action == ACTION_STOP) {
            shutdown()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notif = buildNotif("NetPulse VPN نشط", "جاري تشغيل محرك الالتقاط والبروكسي المحلي...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }

        scope.launch {
            val prefs = app.prefsStore.getSnapshot()
            app.proxyServer.socketProtector = { sock -> protect(sock) }
            val started = app.proxyServer.start(prefs.proxyPort, "VPN + Proxy")
            if (!started) {
                shutdown()
                stopSelf()
                return@launch
            }
            establishVpn(prefs.proxyPort, prefs.filterAllApps, prefs.selectedAppPackages)
        }

        if (telJob?.isActive != true) {
            telJob = scope.launch(Dispatchers.Main.immediate) {
                app.proxyServer.telemetry.collect { t ->
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(
                        NOTIF_ID,
                        buildNotif(
                            "NetPulse VPN + Proxy (:${t.port})",
                            "الطلبات: ${t.capturedCount} • HTTPS المفكوك: ${t.decryptedHttpsCount} • أنفاق TLS: ${t.tunnelCount}"
                        )
                    )
                }
            }
        }
        return START_STICKY
    }

    private fun establishVpn(port: Int, allApps: Boolean, selectedApps: Set<String>) {
        runCatching { vpnInterface?.close() }
        val builder = Builder()
            .setSession("NetPulse Inspector")
            .setMtu(1500)
            .addAddress("10.8.0.2", 32)
            .addRoute("10.8.0.2", 32)

        // Attach local HTTP/HTTPS proxy directly on Android 10+ so internet never breaks for raw sockets!
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val proxyInfo = ProxyInfo.buildDirectProxy("127.0.0.1", port, listOf("localhost", "127.0.0.1"))
            builder.setHttpProxy(proxyInfo)
        }

        if (!allApps && selectedApps.isNotEmpty()) {
            selectedApps.forEach { pkg ->
                if (pkg != packageName) {
                    runCatching { builder.addAllowedApplication(pkg) }
                }
            }
        } else {
            runCatching { builder.addDisallowedApplication(packageName) }
        }

        val pfd = runCatching { builder.establish() }.getOrNull()
        vpnInterface = pfd
        _isVpnActive.value = pfd != null

        // Record TUN lifecycle and inspect any packets routed to the local VPN address
        if (pfd != null) {
            readerJob?.cancel()
            readerJob = scope.launch {
                val app = application as NetPulseApp
                app.repo.recordFlow(
                    CapturedFlowEntity(
                        method = "VPN",
                        scheme = "http",
                        host = "127.0.0.1",
                        port = port,
                        path = "/session-start",
                        protocol = "VPN+Proxy",
                        statusCode = 200,
                        statusMessage = if (allApps) "جميع التطبيقات" else "${selectedApps.size} تطبيقات محددة",
                        tlsMode = "PLAIN",
                        notes = "تم تفعيل VPN + Proxy المحلي على المنفذ $port"
                    )
                )
                val input = FileInputStream(pfd.fileDescriptor)
                val buf = ByteArray(32767)
                while (isActive) {
                    val len = runCatching { input.read(buf) }.getOrDefault(-1)
                    if (len < 0) break
                    if (len > 0) {
                        val pkt = PacketParser.parseIpv4(buf, len) ?: continue
                        val domain = pkt.dnsQueryDomain ?: pkt.tlsSniHost
                        if (!domain.isNullOrBlank()) {
                            val isDns = pkt.dnsQueryDomain != null
                            app.repo.recordFlow(
                                CapturedFlowEntity(
                                    method = if (isDns) "DNS" else "TLS",
                                    scheme = if (isDns) "dns" else "tls",
                                    host = domain,
                                    port = pkt.dstPort,
                                    path = if (isDns) "/query" else "/sni",
                                    protocol = if (isDns) "UDP/53" else "TLS/SNI",
                                    statusCode = 200,
                                    statusMessage = pkt.dstIp,
                                    requestSize = len,
                                    tlsMode = "SNI_ONLY"
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun shutdown() {
        _isVpnActive.value = false
        readerJob?.cancel()
        readerJob = null
        val app = application as NetPulseApp
        app.proxyServer.socketProtector = null
        app.proxyServer.stop()
        runCatching { vpnInterface?.close() }
        vpnInterface = null
    }

    override fun onRevoke() {
        shutdown()
        super.onRevoke()
    }

    override fun onDestroy() {
        shutdown()
        telJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    private fun buildNotif(title: String, text: String): Notification {
        val openPi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPi = PendingIntent.getService(
            this, 1, Intent(this, NetPulseVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(0, "⏹ إيقاف الالتقاط", stopPi)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "netpulse_vpn_channel"
        private const val NOTIF_ID = 7702
        private const val ACTION_STOP = "com.example.netpulse.STOP_VPN"

        private val _isVpnActive = MutableStateFlow(false)
        val isVpnActive: StateFlow<Boolean> = _isVpnActive.asStateFlow()

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, NetPulseVpnService::class.java))
        }

        fun stop(context: Context) {
            runCatching { context.startService(Intent(context, NetPulseVpnService::class.java).setAction(ACTION_STOP)) }
        }
    }
}
