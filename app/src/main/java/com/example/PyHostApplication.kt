package com.example

import android.app.Application
import com.example.pyhost.data.PrefsStore
import com.example.pyhost.data.PyHostDatabase
import com.example.pyhost.engine.FileStorageManager
import com.example.pyhost.engine.PyRuntimeManager
import com.example.pyhost.engine.SshVpsManager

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
        database = PyHostDatabase.getInstance(this)
        prefsStore = PrefsStore(this)
        fileStorage = FileStorageManager(this)
        runtimeManager = PyRuntimeManager(this, database.dao())
        sshManager = SshVpsManager(this)
    }
}
