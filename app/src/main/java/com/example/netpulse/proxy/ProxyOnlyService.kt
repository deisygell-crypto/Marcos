package com.example.netpulse.proxy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.NetPulseApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Standalone Wi-Fi / LAN HTTP/HTTPS Proxy Server Service (Burp / Reqable Proxy-Only Mode).
 * Works on any Android version without VPN consent — great for debugging phones, emulators, or browsers.
 */
class ProxyOnlyService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var telJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as NetPulseApp
        if (intent?.action == ACTION_STOP) {
            app.proxyServer.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notif = buildNotif("NetPulse Proxy نشط", "جاري تهيئة خادم البروكسي المحلي...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }

        scope.launch(Dispatchers.IO) {
            val prefs = app.prefsStore.getSnapshot()
            app.proxyServer.socketProtector = null
            app.proxyServer.start(prefs.proxyPort, "LAN Proxy")
        }

        if (telJob?.isActive != true) {
            telJob = scope.launch {
                app.proxyServer.telemetry.collect { t ->
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(
                        NOTIF_ID,
                        buildNotif(
                            "NetPulse Proxy — ${t.localIp}:${t.port}",
                            "الطلبات الملتقطة: ${t.capturedCount} • HTTPS المفكوك: ${t.decryptedHttpsCount}"
                        )
                    )
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        telJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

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
            this, 1, Intent(this, ProxyOnlyService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(0, "⏹ إيقاف البروكسي", stopPi)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "netpulse_proxy_channel"
        private const val NOTIF_ID = 7701
        private const val ACTION_STOP = "com.example.netpulse.STOP_PROXY"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, ProxyOnlyService::class.java))
        }

        fun stop(context: Context) {
            runCatching { context.startService(Intent(context, ProxyOnlyService::class.java).setAction(ACTION_STOP)) }
        }
    }
}
