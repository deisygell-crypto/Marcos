package com.example.pyhost.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.PyHostApplication
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PyHostService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        _isServiceRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as? PyHostApplication ?: run {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP_ALL -> {
                scope.launch {
                    runCatching { app.runtimeManager.stopAllProjects() }
                    stopForegroundSafely()
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_STOP_SERVICE -> {
                stopForegroundSafely()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val fgOk = startForegroundWithNotification(app.runtimeManager.runningProjects.value.size)
                if (!fgOk) {
                    Log.w("PyHostService", "Unable to enter foreground safely; stopping service to avoid crash.")
                    _isServiceRunning.value = false
                    stopSelf()
                    return START_NOT_STICKY
                }
                _isServiceRunning.value = true

                // Re-apply wake/wifi locks without duplicating collectors
                scope.launch {
                    runCatching {
                        val prefs = app.prefsStore.prefsFlow.first()
                        acquireLocks(prefs.wakeLockEnabled, prefs.wifiLockEnabled)
                    }
                }
                if (observerJob?.isActive != true) {
                    observerJob = scope.launch {
                        app.runtimeManager.runningProjects.collect { running ->
                            updateNotification(running.size)
                        }
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun acquireLocks(enableWake: Boolean, enableWifi: Boolean) {
        releaseLocks()
        if (enableWake) {
            runCatching {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PyHostVPS::HostWakeLock")?.apply {
                    setReferenceCounted(false)
                    acquire(24L * 60L * 60L * 1000L)
                }
            }.onFailure {
                Log.w("PyHostService", "WakeLock acquire skipped: ${it.message}")
            }
        }
        if (enableWifi) {
            runCatching {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                wifiLock = wm?.createWifiLock(mode, "PyHostVPS::HostWifiLock")?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }.onFailure {
                Log.w("PyHostService", "WifiLock acquire skipped: ${it.message}")
            }
        }
    }

    private fun releaseLocks() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
        runCatching {
            if (wifiLock?.isHeld == true) wifiLock?.release()
        }
        wifiLock = null
    }

    private fun startForegroundWithNotification(activeCount: Int): Boolean {
        return try {
            createChannel()
            val notification = buildNotification(activeCount)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (t: Throwable) {
            Log.e("PyHostService", "startForeground failed safely", t)
            false
        }
    }

    private fun updateNotification(activeCount: Int) {
        runCatching {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(NOTIFICATION_ID, buildNotification(activeCount))
        }
    }

    private fun buildNotification(activeCount: Int): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopAllIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PyHostService::class.java).setAction(ACTION_STOP_ALL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = if (activeCount > 0) {
            "خادم بايثون نشط ($activeCount مشروع)"
        } else {
            getString(R.string.notif_title_idle)
        }
        val body = if (activeCount > 0) {
            "الاستضافة المحلية تعمل في الخلفية باستمرار • اضغط لفتح لوحة التحكم"
        } else {
            "الخدمة الخلفية جاهزة لتشغيل وإبقاء ملفات بايثون متصلة"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pyhost)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.notif_stop_all), stopAllIntent)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = getString(R.string.notif_channel_desc)
                }
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.createNotificationChannel(channel)
            }
        }
    }

    private fun stopForegroundSafely() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    override fun onDestroy() {
        observerJob?.cancel()
        observerJob = null
        releaseLocks()
        _isServiceRunning.value = false
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "pyhost_vps_channel"
        private const val NOTIFICATION_ID = 4201
        const val ACTION_START = "com.example.pyhost.action.START"
        const val ACTION_STOP_ALL = "com.example.pyhost.action.STOP_ALL"
        const val ACTION_STOP_SERVICE = "com.example.pyhost.action.STOP_SERVICE"

        private val _isServiceRunning = MutableStateFlow(false)
        val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

        fun start(context: Context): Boolean {
            return try {
                val intent = Intent(context, PyHostService::class.java).setAction(ACTION_START)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (t: Throwable) {
                Log.w("PyHostService", "Service start blocked safely: ${t.message}")
                false
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(Intent(context, PyHostService::class.java).setAction(ACTION_STOP_SERVICE))
            }.onFailure {
                runCatching {
                    context.stopService(Intent(context, PyHostService::class.java))
                }
            }
        }
    }
}
