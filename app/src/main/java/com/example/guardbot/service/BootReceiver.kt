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
                val hasFactory = prefs.factoryMasterToken.isNotBlank() ||
                    app.factoryRepository.getAllBotsOnce().any { it.isEnabled }
                val hasPrimary = prefs.isConfigured && prefs.botToken.isNotBlank()
                if ((hasPrimary || hasFactory) && prefs.autoStartOnBoot && !prefs.userStoppedExplicitly) {
                    runCatching { GuardBotService.start(context) }
                }
            }
        }
    }
}
