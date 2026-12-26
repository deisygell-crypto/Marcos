package com.example.netpulse.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NetPulseApp
import com.example.netpulse.crypto.CaInfo
import com.example.netpulse.data.BreakpointRuleEntity
import com.example.netpulse.data.CapturedFlowEntity
import com.example.netpulse.data.NetPulsePrefs
import com.example.netpulse.data.RepeaterTabEntity
import com.example.netpulse.data.RewriteRuleEntity
import com.example.netpulse.data.SessionEntity
import com.example.netpulse.engine.InterceptDecision
import com.example.netpulse.engine.PendingIntercept
import com.example.netpulse.engine.RequestExporter
import com.example.netpulse.proxy.ProxyOnlyService
import com.example.netpulse.proxy.ProxyTelemetry
import com.example.netpulse.vpn.NetPulseVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.FileInputStream
import java.net.InetSocketAddress
import java.net.Proxy
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

data class AppEntry(
    val label: String,
    val packageName: String,
    val isSystem: Boolean
)

data class CaptureFilters(
    val query: String = "",
    val method: String = "ALL", // ALL, GET, POST, PUT, DELETE, CONNECT, DNS
    val statusGroup: String = "ALL", // ALL, 2XX, 3XX, 4XX, 5XX
    val onlyDecrypted: Boolean = false,
    val onlyBookmarked: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class NetPulseViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NetPulseApp
    private val repo = app.repo
    private val prefsStore = app.prefsStore
    private val ca = app.ca
    private val breakpoints = app.breakpoints
    private val proxyServer = app.proxyServer
    private val repeaterClient = app.repeaterClient

    private val _activeNavTab = MutableStateFlow(0)
    val activeNavTab: StateFlow<Int> = _activeNavTab.asStateFlow()

    private val _selectedFlowId = MutableStateFlow<Long?>(null)
    val selectedFlowId: StateFlow<Long?> = _selectedFlowId.asStateFlow()

    private val _filters = MutableStateFlow(CaptureFilters())
    val filters: StateFlow<CaptureFilters> = _filters.asStateFlow()

    private val _activeRepeaterTabId = MutableStateFlow<Long?>(null)
    val activeRepeaterTabId: StateFlow<Long?> = _activeRepeaterTabId.asStateFlow()

    private val _isSendingRepeater = MutableStateFlow(false)
    val isSendingRepeater: StateFlow<Boolean> = _isSendingRepeater.asStateFlow()

    private val _isRunningSelfTest = MutableStateFlow(false)
    val isRunningSelfTest: StateFlow<Boolean> = _isRunningSelfTest.asStateFlow()

    private val _caInfo = MutableStateFlow(CaInfo("NetPulse Local Root CA", "—", "—", "—", "", false))
    val caInfo: StateFlow<CaInfo> = _caInfo.asStateFlow()

    private val _installedApps = MutableStateFlow<List<AppEntry>>(emptyList())
    val installedApps: StateFlow<List<AppEntry>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    val prefs: StateFlow<NetPulsePrefs> = prefsStore.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NetPulsePrefs())

    val telemetry: StateFlow<ProxyTelemetry> = proxyServer.telemetry
    val isVpnActive: StateFlow<Boolean> = NetPulseVpnService.isVpnActive
    val pendingIntercepts: StateFlow<List<PendingIntercept>> = breakpoints.pending

    val sessions: StateFlow<List<SessionEntity>> = repo.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSessionId: StateFlow<Long> = repo.activeSessionId

    val rawFlows: StateFlow<List<CapturedFlowEntity>> = repo.activeSessionId
        .flatMapLatest { sid -> repo.observeFlows(sid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredFlows: StateFlow<List<CapturedFlowEntity>> = combine(rawFlows, _filters) { list, f ->
        list.filter { flow ->
            val matchesQuery = f.query.isBlank() ||
                flow.host.contains(f.query, true) ||
                flow.path.contains(f.query, true) ||
                flow.query.contains(f.query, true) ||
                flow.method.contains(f.query, true) ||
                flow.statusCode.toString().contains(f.query)
            val matchesMethod = f.method == "ALL" || flow.method.equals(f.method, true)
            val matchesStatus = when (f.statusGroup) {
                "2XX" -> flow.statusCode in 200..299
                "3XX" -> flow.statusCode in 300..399
                "4XX" -> flow.statusCode in 400..499
                "5XX" -> flow.statusCode in 500..599
                else -> true
            }
            val matchesDecrypted = !f.onlyDecrypted || flow.tlsMode == "DECRYPTED"
            val matchesBookmarked = !f.onlyBookmarked || flow.isBookmarked
            matchesQuery && matchesMethod && matchesStatus && matchesDecrypted && matchesBookmarked
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedFlow: StateFlow<CapturedFlowEntity?> = _selectedFlowId
        .flatMapLatest { id ->
            if (id == null) MutableStateFlow(null) else repo.observeFlowById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val rewriteRules: StateFlow<List<RewriteRuleEntity>> = repo.rewriteRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val breakpointRules: StateFlow<List<BreakpointRuleEntity>> = repo.breakpointRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val repeaterTabs: StateFlow<List<RepeaterTabEntity>> = repo.repeaterTabs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshCaInfo()
        viewModelScope.launch {
            repo.ensureDefaultSession()
        }
    }

    fun selectNavTab(index: Int) {
        _activeNavTab.value = index
    }

    fun openFlowDetail(flowId: Long) {
        _selectedFlowId.value = flowId
    }

    fun closeFlowDetail() {
        _selectedFlowId.value = null
    }

    fun updateFilters(transform: (CaptureFilters) -> CaptureFilters) {
        _filters.value = transform(_filters.value)
    }

    fun resetFilters() {
        _filters.value = CaptureFilters()
    }

    fun notify(msg: String) {
        _snackbar.tryEmit(msg)
    }

    fun refreshCaInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            _caInfo.value = ca.getCaInfo()
        }
    }

    fun regenerateCa() {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = ca.regenerateRootCa()
            _caInfo.value = ca.getCaInfo()
            notify(if (ok) "تم توليد شهادة جذرية جديدة — أعد تثبيتها في النظام" else "فشل توليد الشهادة")
        }
    }

    fun startLanProxy(context: Context) {
        ProxyOnlyService.start(context)
        notify("تم تشغيل خادم البروكسي المحلي على المنفذ ${prefs.value.proxyPort}")
    }

    fun stopAllCapture(context: Context) {
        NetPulseVpnService.stop(context)
        ProxyOnlyService.stop(context)
        proxyServer.stop()
        notify("تم إيقاف الالتقاط والبروكسي")
    }

    /**
     * Real end-to-end MITM verification test:
     * Starts LocalProxyServer (if not running) and executes real HTTP & HTTPS requests through
     * 127.0.0.1:<port> using an OkHttp client that trusts NetPulse's own BouncyCastle Root CA.
     */
    fun runSelfTest(context: Context) {
        if (_isRunningSelfTest.value) return
        viewModelScope.launch {
            _isRunningSelfTest.value = true
            try {
                val port = prefs.value.proxyPort
                if (!telemetry.value.isRunning) {
                    ProxyOnlyService.start(context)
                    var waited = 0
                    while (!telemetry.value.isRunning && waited < 3000) {
                        delay(150)
                        waited += 150
                    }
                    if (!telemetry.value.isRunning) {
                        notify("تعذر تشغيل البروكسي للاختبار — تأكد من توفر المنفذ $port")
                        return@launch
                    }
                }

                val summary = withContext(Dispatchers.IO) {
                    val certFile = ca.getCertFile()
                    val cf = CertificateFactory.getInstance("X.509")
                    val caCert = FileInputStream(certFile).use { cf.generateCertificate(it) as X509Certificate }
                    val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
                        load(null, null)
                        setCertificateEntry("netpulse_ca", caCert)
                    }
                    val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
                        init(ks)
                    }
                    val trustManager = tmf.trustManagers.filterIsInstance<X509TrustManager>().first()
                    val sslCtx = SSLContext.getInstance("TLS").apply {
                        init(null, arrayOf(trustManager), null)
                    }
                    val client = OkHttpClient.Builder()
                        .proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", port)))
                        .protocols(listOf(okhttp3.Protocol.HTTP_1_1))
                        .sslSocketFactory(sslCtx.socketFactory, trustManager)
                        .connectTimeout(12, TimeUnit.SECONDS)
                        .readTimeout(15, TimeUnit.SECONDS)
                        .build()

                    var okCount = 0
                    var lastErr: String? = null
                    val checks = listOf(
                        Request.Builder().url("http://httpbin.org/get?source=netpulse_test").get().build(),
                        Request.Builder().url("https://httpbin.org/get?tls=decrypted").get().build(),
                        Request.Builder()
                            .url("https://httpbin.org/post")
                            .post("""{"app":"NetPulse","mode":"MITM_SELF_TEST","ok":true}""".toRequestBody("application/json".toMediaType()))
                            .build()
                    )
                    checks.forEach { req ->
                        try {
                            client.newCall(req).execute().use { res ->
                                res.body?.string()
                                if (res.code in 200..499) okCount++
                            }
                        } catch (e: Exception) {
                            lastErr = "${e.javaClass.simpleName}: ${e.message.orEmpty()}"
                        }
                    }
                    Triple(okCount, checks.size, lastErr)
                }
                if (summary.first == summary.second) {
                    notify("نجح اختبار الالتقاط الحقيقي: ${summary.first}/${summary.second} (HTTP + HTTPS مفكوك)")
                } else {
                    val errHint = summary.third?.let { " • $it" }.orEmpty()
                    notify("نتيجة الاختبار: ${summary.first}/${summary.second}$errHint")
                }
            } catch (e: Exception) {
                notify("فشل الاختبار: ${e.message ?: "تحقق من اتصال الإنترنت"}")
            } finally {
                _isRunningSelfTest.value = false
            }
        }
    }

    // Flow actions
    fun toggleBookmark(flow: CapturedFlowEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setBookmarked(flow.id, !flow.isBookmarked)
        }
    }

    fun updateFlowNotes(id: Long, notes: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setFlowNotes(id, notes)
            notify("تم حفظ الملاحظة")
        }
    }

    fun deleteFlow(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteFlow(id)
            if (_selectedFlowId.value == id) _selectedFlowId.value = null
            notify("تم حذف الطلب")
        }
    }

    fun clearActiveSessionFlows() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearSessionFlows(activeSessionId.value)
            proxyServer.resetCounters()
            _selectedFlowId.value = null
            notify("تم مسح طلبات الجلسة الحالية")
        }
    }

    fun clearAllFlows() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearAllFlows()
            proxyServer.resetCounters()
            _selectedFlowId.value = null
            notify("تم مسح جميع السجلات")
        }
    }

    // Sessions
    fun createSession(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.createAndActivateSession(name)
            notify("تم إنشاء وتفعيل جلسة: $name")
        }
    }

    fun switchSession(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.switchSession(id)
            _selectedFlowId.value = null
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteSession(id)
            notify("تم حذف الجلسة")
        }
    }

    fun exportActiveSessionHar(context: Context) {
        viewModelScope.launch {
            val sid = activeSessionId.value
            val sessionName = sessions.value.firstOrNull { it.id == sid }?.name ?: "NetPulse_Session"
            val flows = withContext(Dispatchers.IO) { repo.getFlowsForExport(sid) }
            if (flows.isEmpty()) {
                notify("لا توجد طلبات لتصديرها في هذه الجلسة")
                return@launch
            }
            val intent = withContext(Dispatchers.IO) {
                val har = RequestExporter.buildHarJson(sessionName, flows)
                val safeName = "netpulse_${sid}_${System.currentTimeMillis()}.har"
                RequestExporter.shareFile(context, safeName, har, "application/json")
            }
            runCatching { context.startActivity(Intent.createChooser(intent, "تصدير ملف HAR")) }
        }
    }

    // Breakpoint queue actions
    fun resolveIntercept(id: Long, decision: InterceptDecision) {
        breakpoints.resolve(id, decision)
    }

    fun forwardAllIntercepts() {
        breakpoints.forwardAll()
        notify("تم تمرير جميع الطلبات المعلقة")
    }

    fun dropAllIntercepts() {
        breakpoints.dropAll()
        notify("تم إسقاط جميع الطلبات المعلقة")
    }

    // Breakpoint rules CRUD
    fun saveBreakpointRule(rule: BreakpointRuleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveBreakpointRule(rule)
            notify("تم حفظ قاعدة الاعتراض")
        }
    }

    fun setBreakpointRuleEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setBreakpointEnabled(id, enabled)
        }
    }

    fun deleteBreakpointRule(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteBreakpointRule(id)
            notify("تم حذف قاعدة الاعتراض")
        }
    }

    // Rewrite rules CRUD
    fun saveRewriteRule(rule: RewriteRuleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveRewriteRule(rule)
            notify("تم حفظ قاعدة إعادة الكتابة")
        }
    }

    fun setRewriteRuleEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setRewriteEnabled(id, enabled)
        }
    }

    fun deleteRewriteRule(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteRewriteRule(id)
            notify("تم حذف القاعدة")
        }
    }

    fun createQuickMockFromFlow(flow: CapturedFlowEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val pattern = (flow.host + flow.path).take(80)
            repo.saveRewriteRule(
                RewriteRuleEntity(
                    name = "Mock ${flow.host}",
                    matchPattern = pattern,
                    ruleType = "MOCK_RESPONSE",
                    replacementValue = flow.responseBody.ifBlank { """{"mocked":true,"source":"NetPulse"}""" },
                    mockStatusCode = if (flow.statusCode in 100..599) flow.statusCode else 200,
                    mockContentType = flow.contentType.ifBlank { "application/json" }
                )
            )
            _selectedFlowId.value = null
            _activeNavTab.value = 1
            notify("تم إنشاء قاعدة Mock — راجعها في تبويب الاعتراض")
        }
    }

    // Repeater
    fun selectRepeaterTab(id: Long) {
        _activeRepeaterTabId.value = id
    }

    fun createRepeaterTab(title: String = "طلب جديد", url: String = "https://httpbin.org/get") {
        viewModelScope.launch(Dispatchers.IO) {
            val id = repo.saveRepeaterTab(
                RepeaterTabEntity(title = title, url = url)
            )
            _activeRepeaterTabId.value = id
        }
    }

    fun sendFlowToRepeater(flow: CapturedFlowEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val title = "${flow.method} ${flow.host.take(18)}"
            val id = repo.saveRepeaterTab(
                RepeaterTabEntity(
                    title = title,
                    method = if (flow.method in listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")) flow.method else "GET",
                    url = flow.fullUrl,
                    headers = flow.requestHeaders.ifBlank { "Accept: */*" },
                    body = flow.requestBody
                )
            )
            _activeRepeaterTabId.value = id
            _selectedFlowId.value = null
            _activeNavTab.value = 2
            notify("تم إرسال الطلب إلى المكرّر")
        }
    }

    fun saveRepeaterTab(tab: RepeaterTabEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveRepeaterTab(tab.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun deleteRepeaterTab(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteRepeaterTab(id)
            if (_activeRepeaterTabId.value == id) _activeRepeaterTabId.value = null
        }
    }

    fun executeRepeater(tab: RepeaterTabEntity, ignoreTlsErrors: Boolean) {
        if (_isSendingRepeater.value) return
        viewModelScope.launch {
            _isSendingRepeater.value = true
            try {
                val res = repeaterClient.send(
                    method = tab.method,
                    url = tab.url,
                    rawHeaders = tab.headers,
                    bodyText = tab.body,
                    ignoreTlsErrors = ignoreTlsErrors
                )
                val updated = tab.copy(
                    lastStatusCode = res.statusCode,
                    lastDurationMs = res.durationMs,
                    lastResponseHeaders = res.headers,
                    lastResponseBody = res.error ?: res.body,
                    updatedAtMs = System.currentTimeMillis()
                )
                withContext(Dispatchers.IO) {
                    val savedId = repo.saveRepeaterTab(updated)
                    _activeRepeaterTabId.value = savedId
                }
                if (res.error != null) {
                    notify("فشل الطلب: ${res.error}")
                } else {
                    notify("استجاب الخادم: ${res.statusCode} في ${res.durationMs}ms")
                }
            } finally {
                _isSendingRepeater.value = false
            }
        }
    }

    // Settings / Prefs
    fun updateProxyPort(port: Int) = viewModelScope.launch {
        prefsStore.setProxyPort(port)
        notify("تم حفظ المنفذ $port — أعد تشغيل الالتقاط لتطبيقه")
    }
    fun updateSslDecryption(enabled: Boolean) = viewModelScope.launch { prefsStore.setSslDecryption(enabled) }
    fun updateBlockQuic(enabled: Boolean) = viewModelScope.launch { prefsStore.setBlockQuic(enabled) }
    fun updateCaptureDns(enabled: Boolean) = viewModelScope.launch { prefsStore.setCaptureDns(enabled) }
    fun updateCaptureSni(enabled: Boolean) = viewModelScope.launch { prefsStore.setCaptureSni(enabled) }
    fun updateBreakpointsMaster(enabled: Boolean) = viewModelScope.launch { prefsStore.setBreakpointsMaster(enabled) }
    fun updateRewriteMaster(enabled: Boolean) = viewModelScope.launch { prefsStore.setRewriteMaster(enabled) }
    fun updateSslBypassHosts(raw: String) = viewModelScope.launch {
        prefsStore.setSslBypassHosts(raw)
        notify("تم تحديث قائمة استثناءات SSL")
    }
    fun updateDarkTheme(dark: Boolean) = viewModelScope.launch { prefsStore.setDarkTheme(dark) }
    fun updateAppFilter(allApps: Boolean, packages: Set<String>) = viewModelScope.launch {
        prefsStore.setAppFilter(allApps, packages)
    }

    // Play-safe launcher app listing (no QUERY_ALL_PACKAGES needed)
    fun loadInstalledApps() {
        if (_appsLoading.value) return
        viewModelScope.launch {
            _appsLoading.value = true
            val list = withContext(Dispatchers.IO) {
                val pm = app.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = pm.queryIntentActivities(intent, 0)
                resolved.mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == app.packageName) return@mapNotNull null
                    val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                    val isSys = (info.activityInfo.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                    AppEntry(label = label, packageName = pkg, isSystem = isSys)
                }
                    .distinctBy { it.packageName }
                    .sortedBy { it.label.lowercase() }
            }
            _installedApps.value = list
            _appsLoading.value = false
        }
    }
}
