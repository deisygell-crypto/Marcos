package com.example.guardbot.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.GuardBotApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val app = context.applicationContext as? GuardBotApplication ?: return
            CoroutineScope(Dispatchers.IO).launch {
                val prefs = app.prefsStore.getSnapshot()
                if (prefs.isConfigured && prefs.autoStartOnBoot && !prefs.userStoppedExplicitly && prefs.botToken.isNotBlank()) {
                    runCatching { GuardBotService.start(context) }
                }
            }
        }
    }
}
