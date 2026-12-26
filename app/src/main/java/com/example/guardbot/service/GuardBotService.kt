package com.example.guardbot.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.GuardBotApplication
import com.example.MainActivity
import com.example.R
import com.example.guardbot.telegram.EngineStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GuardBotService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var telemetryJob: Job? = null
    private var watchdogJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    @Volatile
    private var stoppedByUser = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        acquireLocks()
        registerNetworkWatcher()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as GuardBotApplication

        if (intent?.action == ACTION_STOP) {
            stoppedByUser = true
            serviceScope.launch(Dispatchers.IO) {
                app.prefsStore.setUserStoppedExplicitly(true)
            }
            app.pollingManager.stop()
            app.factorySupervisor.stopAll()
            watchdogJob?.cancel()
            releaseLocks()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        stoppedByUser = false
        serviceScope.launch(Dispatchers.IO) {
            app.prefsStore.setUserStoppedExplicitly(false)
        }

        val initialNotif = buildNotification(
            getString(R.string.notif_title_running),
            "محرك الحماية ومصنع البوتات يعملان 24/7 في الخلفية..."
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, initialNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, initialNotif)
        }

        acquireLocks()
        app.pollingManager.start()
        app.factorySupervisor.startAll()

        if (watchdogJob?.isActive != true) {
            watchdogJob = serviceScope.launch(Dispatchers.IO) {
                while (isActive && !stoppedByUser) {
                    delay(30_000L)
                    if (stoppedByUser) break
                    val p = app.prefsStore.getSnapshot()
                    if (p.isConfigured && p.botToken.isNotBlank()) app.pollingManager.ensureAlive()
                    app.factorySupervisor.ensureAllAlive()
                    acquireLocks()
                }
            }
        }

        if (telemetryJob?.isActive != true) {
            telemetryJob = serviceScope.launch {
                combine(
                    app.pollingManager.telemetry,
                    app.factorySupervisor.telemetry
                ) { primary, factory -> primary to factory }.collect { (t, f) ->
                    if (stoppedByUser) return@collect
                    val title = when {
                        t.status == EngineStatus.RUNNING && f.masterStatus == EngineStatus.RUNNING ->
                            "🛡 الحماية + 🏭 المصنع نشطان (${f.activeChildCount} بوت فرعي)"
                        t.status == EngineStatus.RUNNING ->
                            "🛡 درع تلجرام نشط — @${t.botUsername}"
                        f.masterStatus == EngineStatus.RUNNING ->
                            "🏭 مصنع البوتات نشط (${f.activeChildCount} بوت فرعي)"
                        t.status == EngineStatus.CONNECTING || f.masterStatus == EngineStatus.CONNECTING ->
                            "⏳ جاري الاتصال بخوادم تلجرام..."
                        t.status == EngineStatus.RECONNECTING || f.masterStatus == EngineStatus.RECONNECTING ->
                            "🔄 جاري إعادة الاتصال تلقائياً..."
                        t.status == EngineStatus.ERROR || f.masterStatus == EngineStatus.ERROR ->
                            "⚠️ تنبيه في اتصال أحد المحركات"
                        else -> getString(R.string.notif_title_paused)
                    }
                    val body = buildString {
                        if (t.status == EngineStatus.RUNNING) {
                            append("السرعة: ${t.lastPingMs}ms • التحديثات: ${t.updatesReceived}")
                        } else if (!t.lastError.isNullOrBlank()) {
                            append(t.lastError)
                        }
                        if (f.totalChildCount > 0 || f.masterStatus != EngineStatus.STOPPED) {
                            if (isNotEmpty()) append(" | ")
                            append("المصنع: ${f.activeChildCount}/${f.totalChildCount} نشط")
                        }
                        if (isEmpty()) append("استضافة دائمة حتى بعد إطفاء الشاشة")
                    }
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(NOTIFICATION_ID, buildNotification(title, body))
                }
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val app = application as GuardBotApplication
        if (!stoppedByUser) {
            serviceScope.launch(Dispatchers.IO) {
                val p = app.prefsStore.getSnapshot()
                val hasActiveBot = p.isConfigured || p.factoryMasterToken.isNotBlank() ||
                    app.factoryRepository.getAllBotsOnce().any { it.isEnabled }
                if (hasActiveBot && !p.userStoppedExplicitly) {
                    scheduleRestart(applicationContext, 1500L)
                }
            }
        }
    }

    override fun onDestroy() {
        unregisterNetworkWatcher()
        if (!stoppedByUser) {
            // Unexpected OS kill: schedule rapid restart unless user explicitly stopped
            scheduleRestart(applicationContext, 2000L)
        }
        releaseLocks()
        watchdogJob?.cancel()
        telemetryJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acquireLocks() {
        runCatching {
            if (wakeLock?.isHeld != true) {
                val pm = getSystemService(PowerManager::class.java)
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GuardShieldBot::HostWakeLock")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }
        }
        runCatching {
            if (wifiLock?.isHeld != true) {
                val wm = applicationContext.getSystemService(WifiManager::class.java)
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm?.createWifiLock(mode, "GuardShieldBot::HostWifiLock")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }
        }
    }

    private fun releaseLocks() {
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        runCatching { if (wifiLock?.isHeld == true) wifiLock?.release() }
    }

    private fun registerNetworkWatcher() {
        if (networkCallback != null) return
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (!stoppedByUser) {
                    val app = application as GuardBotApplication
                    app.pollingManager.ensureAlive()
                    app.factorySupervisor.ensureAllAlive()
                }
            }
        }
        runCatching {
            cm.registerNetworkCallback(request, cb)
            networkCallback = cb
        }
    }

    private fun unregisterNetworkWatcher() {
        val cb = networkCallback ?: return
        val cm = getSystemService(ConnectivityManager::class.java)
        runCatching { cm?.unregisterNetworkCallback(cb) }
        networkCallback = null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
                setSound(null, null)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(title: String, content: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, GuardBotService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_guard)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openIntent)
            .addAction(0, "⏹ إيقاف الكل", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "guard_bot_host_channel"
        private const val NOTIFICATION_ID = 4202
        private const val ACTION_STOP = "com.example.guardbot.HOST_STOP"

        fun start(context: Context) {
            val intent = Intent(context, GuardBotService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, GuardBotService::class.java).setAction(ACTION_STOP)
            runCatching { context.startService(intent) }
        }

        private fun scheduleRestart(context: Context, delayMs: Long) {
            runCatching {
                val restartIntent = Intent(context, GuardBotService::class.java)
                val pi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    PendingIntent.getForegroundService(
                        context,
                        909,
                        restartIntent,
                        PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                    )
                } else {
                    PendingIntent.getService(
                        context,
                        909,
                        restartIntent,
                        PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
                val am = context.getSystemService(AlarmManager::class.java)
                am?.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + delayMs,
                    pi
                )
            }
        }
    }
}
