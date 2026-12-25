package com.example

import android.app.Application
import android.util.Log
import com.example.pyhost.data.PrefsStore
import com.example.pyhost.data.PyHostDatabase
import com.example.pyhost.engine.FileStorageManager
import com.example.pyhost.engine.PyRuntimeManager
import com.example.pyhost.engine.SshVpsManager
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PyHostApplication : Application() {
    lateinit var database: PyHostDatabase
        private set
    lateinit var prefsStore: PrefsStore
        private set
    lateinit var fileStorage: FileStorageManager
        private set
    lateinit var runtimeManager: PyRuntimeManager
        private set
    lateinit var sshManager: SshVpsManager
        private set

    override fun onCreate() {
        super.onCreate()
        installCrashRecorder()
        database = PyHostDatabase.getInstance(this)
        prefsStore = PrefsStore(this)
        fileStorage = FileStorageManager(this)
        runtimeManager = PyRuntimeManager(this, database.dao())
        sshManager = SshVpsManager(this)
    }

    private fun installCrashRecorder() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val report = "[$ts] Thread: ${thread.name}\n$sw\n"
                File(filesDir, "last_crash.log").writeText(report)
                Log.e("PyHostCrash", report)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
