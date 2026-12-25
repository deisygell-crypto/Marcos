package com.example.guardbot.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.GuardBotApplication
import com.example.MainActivity
import com.example.R
import com.example.guardbot.telegram.EngineStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GuardBotService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as GuardBotApplication
        if (intent?.action == ACTION_STOP) {
            app.pollingManager.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification(getString(R.string.notif_title_running), "جاري تجهيز الاتصال بتلجرام..."))
        app.pollingManager.start()

        serviceScope.launch {
            app.pollingManager.telemetry.collect { t ->
                val title = when (t.status) {
                    EngineStatus.RUNNING -> "درع تلجرام يعمل — @${t.botUsername}"
                    EngineStatus.CONNECTING -> "جاري الاتصال بخوادم تلجرام..."
                    EngineStatus.ERROR -> "مشكلة في الاتصال بالبوت"
                    EngineStatus.STOPPED -> getString(R.string.notif_title_paused)
                }
                val body = when (t.status) {
                    EngineStatus.RUNNING -> "التحديثات المعالجة: ${t.updatesReceived} | السرعة: ${t.lastPingMs}ms"
                    EngineStatus.ERROR -> t.lastError ?: "إعادة المحاولة تلقائياً..."
                    else -> "حماية المجموعات والقنوات في الخلفية"
                }
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(NOTIFICATION_ID, buildNotification(title, body))
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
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
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.notif_action_stop), stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "guard_bot_engine_channel"
        private const val NOTIFICATION_ID = 4102
        private const val ACTION_STOP = "com.example.guardbot.STOP"

        fun start(context: Context) {
            val intent = Intent(context, GuardBotService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, GuardBotService::class.java).setAction(ACTION_STOP)
            runCatching { context.startService(intent) }
        }
    }
}
