package com.example

import android.app.Application
import com.example.netpulse.crypto.CertificateAuthority
import com.example.netpulse.data.NetPulseDatabase
import com.example.netpulse.data.NetPulsePrefsStore
import com.example.netpulse.data.NetPulseRepository
import com.example.netpulse.engine.BreakpointManager
import com.example.netpulse.engine.RepeaterClient
import com.example.netpulse.proxy.LocalProxyServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NetPulseApp : Application() {
    lateinit var database: NetPulseDatabase
        private set
    lateinit var repo: NetPulseRepository
        private set
    lateinit var prefsStore: NetPulsePrefsStore
        private set
    lateinit var ca: CertificateAuthority
        private set
    lateinit var breakpoints: BreakpointManager
        private set
    lateinit var proxyServer: LocalProxyServer
        private set
    lateinit var repeaterClient: RepeaterClient
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = NetPulseDatabase.getInstance(this)
        repo = NetPulseRepository(database.dao())
        prefsStore = NetPulsePrefsStore(this)
        ca = CertificateAuthority(this)
        breakpoints = BreakpointManager()
        proxyServer = LocalProxyServer(ca, repo, prefsStore, breakpoints)
        repeaterClient = RepeaterClient()

        appScope.launch {
            repo.ensureDefaultSession()
            ca.ensureInitialized()
        }
    }
}
