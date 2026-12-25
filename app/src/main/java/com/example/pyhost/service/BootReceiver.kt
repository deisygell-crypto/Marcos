package com.example.pyhost.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PyHostApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pending = goAsync()
        val app = context.applicationContext as? PyHostApplication ?: run {
            pending.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.prefsStore.prefsFlow.first()
                if (prefs.autoStartOnBoot) {
                    val autoProjects = app.database.dao().getAutoStartProjects()
                    if (autoProjects.isNotEmpty()) {
                        runCatching { PyHostService.start(context) }
                        autoProjects.forEach { proj ->
                            val dir = app.fileStorage.getProjectDir(proj.id)
                            app.runtimeManager.startProject(proj, dir)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
