package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.moodvoice.bot.BotRuntimeBus
import com.example.moodvoice.data.ArabicVoiceSynthesizer
import com.example.moodvoice.data.TelegramApiClient
import com.example.moodvoice.data.VoicePrefsStore
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MoodVoiceApp : Application() {
    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    val prefsStore by lazy { VoicePrefsStore(this) }
    val telegramClient by lazy { TelegramApiClient(okHttpClient) }
    val voiceSynthesizer by lazy { ArabicVoiceSynthesizer(this, okHttpClient) }
    val runtimeBus by lazy { BotRuntimeBus() }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_BOT_STATUS,
                getString(R.string.notif_channel_bot),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_bot_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_BOT_STATUS = "mood_voice_bot_channel"
    }
}
