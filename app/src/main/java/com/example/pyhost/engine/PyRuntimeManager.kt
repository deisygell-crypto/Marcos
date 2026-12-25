package com.example.pyhost.engine

import android.content.Context
import android.util.Log
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.example.pyhost.data.AuditLogEntity
import com.example.pyhost.data.LogLevel
import com.example.pyhost.data.ProjectStatus
import com.example.pyhost.data.PyHostDao
import com.example.pyhost.data.PyProjectEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

data class ConsoleLine(
    val id: Long,
    val text: String,
    val isError: Boolean
)

data class InstalledPackage(
    val name: String,
    val version: String,
    val summary: String = ""
)

data class PackageInstallResult(
    val ok: Boolean,
    val message: String,
    val installed: List<String> = emptyList(),
    val skippedNative: List<String> = emptyList()
)

data class PythonRuntimeInfo(
    val pythonVersion: String = "—",
    val implementation: String = "CPython",
    val machine: String = "—",
    val cpuCount: Int = 1,
    val activeThreads: Int = 1,
    val packages: List<InstalledPackage> = emptyList(),
    val claimedPorts: List<Int> = emptyList(),
    val maxConcurrentProjects: Int = 15,
    val isInitialized: Boolean = false,
    val initError: String? = null
)

data class SyntaxCheckResult(
    val valid: Boolean,
    val message: String,
    val line: Int = 0
)

data class ReplResult(
    val output: String,
    val isError: Boolean
)

data class RunningProjectMeta(
    val projectId: String,
    val startedAt: Long,
    val entryFile: String,
    val assignedPort: Int = 0,
    val threadId: Long = 0L,
    val sectionSlot: Int = 0,
    val sectionId: String = ""
)

data class TelegramConnectionTestResult(
    val ok: Boolean,
    val statusCode: Int = 0,
    val latencyMs: Int = 0,
    val targetUrl: String = "",
    val mode: String = "",
    val message: String = ""
)

class PyRuntimeCallback(
    private val onLogEvent: (String, String, Boolean) -> Unit,
    private val onStatusEvent: (String, String, Int, String) -> Unit
) {
    @Suppress("unused")
    fun onLog(projectId: String, line: String, isError: Boolean) {
        try {
            onLogEvent(projectId, line, isError)
        } catch (t: Throwable) {
            Log.w("PyRuntimeCallback", "onLog error guarded", t)
        }
    }

    @Suppress("unused")
    fun onStatusChange(projectId: String, state: String, exitCode: Int, message: String) {
        try {
            onStatusEvent(projectId, state, exitCode, message)
        } catch (t: Throwable) {
            Log.w("PyRuntimeCallback", "onStatusChange error guarded", t)
        }
    }
}

class PyRuntimeManager(
    private val context: Context,
    private val dao: PyHostDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initMutex = Mutex()
    private val initialized = AtomicBoolean(false)
    @Volatile private var runnerModule: PyObject? = null
    private var lineSeq = 0L

    private val maxBufferLines = 600
    private val _runningIds = MutableStateFlow<Map<String, RunningProjectMeta>>(emptyMap())
    val runningProjects: StateFlow<Map<String, RunningProjectMeta>> = _runningIds.asStateFlow()

    private val _logsByProject = MutableStateFlow<Map<String, List<ConsoleLine>>>(emptyMap())
    val logsByProject: StateFlow<Map<String, List<ConsoleLine>>> = _logsByProject.asStateFlow()

    private val _runtimeInfo = MutableStateFlow(PythonRuntimeInfo())
    val runtimeInfo: StateFlow<PythonRuntimeInfo> = _runtimeInfo.asStateFlow()

    private val userStoppedSet = ConcurrentHashMap.newKeySet<String>()
    private val lastRestartAt = ConcurrentHashMap<String, Long>()

    val logsDir: File
        get() = File(context.filesDir, "pyhost_logs").apply { mkdirs() }

    private val callback = PyRuntimeCallback(
        onLogEvent = { projectId, line, isError ->
            appendLog(projectId, line, isError)
        },
        onStatusEvent = { projectId, state, exitCode, message ->
            handleStatusChange(projectId, state, exitCode, message)
        }
    )

    suspend fun ensureInitialized(): Boolean = withContext(Dispatchers.IO) {
        if (initialized.get() && runnerModule != null) return@withContext true
        initMutex.withLock {
            if (initialized.get() && runnerModule != null) return@withLock true
            try {
                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(context.applicationContext))
                }
                val py = Python.getInstance()
                val mod = py.getModule("pyhost_runner")
                val infoJson = mod.callAttr("init_engine", logsDir.absolutePath, callback).toString()
                runnerModule = mod
                initialized.set(true)
                _runtimeInfo.value = parseRuntimeInfo(infoJson).copy(isInitialized = true, initError = null)
                runCatching {
                    dao.insertAuditLog(
                        AuditLogEntity(
                            source = "SYSTEM",
                            level = LogLevel.SUCCESS.name,
                            message = "محرك Python ${_runtimeInfo.value.pythonVersion} المعزول جاهز (${_runtimeInfo.value.packages.size} حزمة مدمجة)"
                        )
                    )
                }
                true
            } catch (t: Throwable) {
                Log.e("PyRuntimeManager", "Failed to initialize Python", t)
                _runtimeInfo.value = _runtimeInfo.value.copy(
                    isInitialized = false,
                    initError = t.message ?: "تعذّر تهيئة محرك بايثون"
                )
                false
            }
        }
    }

    suspend fun refreshRuntimeInfo() = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext
        runCatching {
            val infoJson = runnerModule?.callAttr("get_runtime_info_json")?.toString().orEmpty()
            if (infoJson.isNotEmpty()) {
                _runtimeInfo.value = parseRuntimeInfo(infoJson).copy(isInitialized = true, initError = null)
            }
        }
    }

    suspend fun applyNetworkConfig(
        proxyUrl: String,
        telegramApiBaseUrl: String,
        forceIpv4: Boolean
    ) = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) return@withContext
        runCatching {
            runnerModule?.callAttr(
                "set_network_config",
                proxyUrl.trim(),
                telegramApiBaseUrl.trim().trimEnd('/'),
                forceIpv4
            )
        }
    }

    suspend fun testTelegramConnection(
        proxyUrl: String,
        telegramApiBaseUrl: String,
        forceIpv4: Boolean
    ): TelegramConnectionTestResult = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            return@withContext TelegramConnectionTestResult(
                ok = false,
                message = "محرك بايثون غير جاهز بعد"
            )
        }
        runCatching {
            val raw = runnerModule?.callAttr(
                "test_telegram_connection_json",
                proxyUrl.trim(),
                telegramApiBaseUrl.trim().trimEnd('/'),
                forceIpv4
            )?.toString().orEmpty()
            val obj = JSONObject(raw)
            TelegramConnectionTestResult(
                ok = obj.optBoolean("ok", false),
                statusCode = obj.optInt("statusCode", 0),
                latencyMs = obj.optInt("latencyMs", 0),
                targetUrl = obj.optString("targetUrl", ""),
                mode = obj.optString("mode", ""),
                message = obj.optString("message", "")
            )
        }.getOrElse {
            TelegramConnectionTestResult(
                ok = false,
                message = "تعذّر إجراء الاختبار: ${it.message ?: "خطأ غير معروف"}"
            )
        }
    }

    suspend fun startProject(project: PyProjectEntity, projectDir: File): Result<Int> =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) {
                return@withContext Result.failure(
                    IllegalStateException(_runtimeInfo.value.initError ?: "محرك بايثون غير جاهز")
                )
            }
            userStoppedSet.remove(project.id)
            val entryFile = project.entryFile.trim().ifEmpty { "main.py" }
            val argsList = parseArguments(project.arguments)
            val argsJson = JSONArray(argsList).toString()
            val envJson = project.envVarsJson.ifBlank { "{}" }

            val responseStr = try {
                runnerModule?.callAttr(
                    "start_project",
                    project.id,
                    projectDir.absolutePath,
                    entryFile,
                    argsJson,
                    envJson,
                    project.localPort,
                    project.slotNumber
                )?.toString().orEmpty()
            } catch (t: Throwable) {
                return@withContext Result.failure(t)
            }

            val obj = runCatching { JSONObject(responseStr) }.getOrNull()
            if (obj != null && obj.optBoolean("ok", false)) {
                val now = System.currentTimeMillis()
                val assignedPort = obj.optInt("assignedPort", project.localPort)
                val tid = obj.optLong("threadId", 0L)
                val slotNum = obj.optInt("sectionSlot", project.slotNumber)
                val secId = obj.optString("sectionId", project.displaySectionId)
                _runningIds.update { current ->
                    current + (project.id to RunningProjectMeta(project.id, now, entryFile, assignedPort, tid, slotNum, secId))
                }
                dao.updateProject(
                    project.copy(
                        status = ProjectStatus.RUNNING.name,
                        lastExitCode = 0,
                        lastRunAt = now,
                        assignedPort = assignedPort,
                        slotNumber = if (project.slotNumber > 0) project.slotNumber else slotNum,
                        isolatedSectionId = project.isolatedSectionId.ifBlank { secId }
                    )
                )
                dao.insertAuditLog(
                    AuditLogEntity(
                        source = "LOCAL",
                        level = LogLevel.INFO.name,
                        message = "بدأ تشغيل معزول [$secId]: ${project.name}" + (if (assignedPort > 0) " (Port $assignedPort)" else "")
                    )
                )
                refreshRuntimeInfo()
                Result.success(assignedPort)
            } else {
                val err = obj?.optString("error")?.ifBlank { null } ?: "تعذّر تشغيل المشروع"
                Result.failure(IllegalStateException(err))
            }
        }

    suspend fun stopProject(projectId: String, projectName: String = projectId): Boolean =
        withContext(Dispatchers.IO) {
            userStoppedSet.add(projectId)
            val ok = runCatching {
                runnerModule?.callAttr("stop_project", projectId)
                true
            }.getOrDefault(false)
            _runningIds.update { it - projectId }
            dao.updateProjectStatus(projectId, ProjectStatus.STOPPED.name, 0, System.currentTimeMillis())
            dao.insertAuditLog(
                AuditLogEntity(
                    source = "LOCAL",
                    level = LogLevel.WARN.name,
                    message = "تم إيقاف المشروع: $projectName"
                )
            )
            refreshRuntimeInfo()
            ok
        }

    suspend fun stopAllProjects() = withContext(Dispatchers.IO) {
        val ids = _runningIds.value.keys.toList()
        userStoppedSet.addAll(ids)
        runCatching { runnerModule?.callAttr("stop_all_projects") }
        _runningIds.value = emptyMap()
        val now = System.currentTimeMillis()
        ids.forEach { id ->
            dao.updateProjectStatus(id, ProjectStatus.STOPPED.name, 0, now)
        }
        if (ids.isNotEmpty()) {
            dao.insertAuditLog(
                AuditLogEntity(
                    source = "SYSTEM",
                    level = LogLevel.WARN.name,
                    message = "تم إيقاف جميع المشاريع المعزولة (${ids.size})"
                )
            )
        }
        refreshRuntimeInfo()
    }

    suspend fun restartProject(project: PyProjectEntity, projectDir: File): Result<Int> {
        stopProject(project.id, project.name)
        delay(250)
        return startProject(project, projectDir)
    }

    suspend fun listProjectPackages(projectDir: File): List<InstalledPackage> =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) return@withContext emptyList()
            runCatching {
                val json = runnerModule?.callAttr("list_project_packages_json", projectDir.absolutePath)?.toString().orEmpty()
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(InstalledPackage(o.optString("name"), o.optString("version"), o.optString("summary")))
                    }
                }
            }.getOrDefault(emptyList())
        }

    suspend fun installProjectPackage(projectDir: File, pkgSpec: String): PackageInstallResult =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) {
                return@withContext PackageInstallResult(false, "محرك بايثون غير جاهز")
            }
            runCatching {
                val json = runnerModule?.callAttr("install_project_package_json", projectDir.absolutePath, pkgSpec.trim())?.toString().orEmpty()
                val o = JSONObject(json)
                val instArr = o.optJSONArray("installed") ?: JSONArray()
                val skipArr = o.optJSONArray("skippedNative") ?: JSONArray()
                PackageInstallResult(
                    ok = o.optBoolean("ok", false),
                    message = o.optString("message", ""),
                    installed = List(instArr.length()) { instArr.optString(it) },
                    skippedNative = List(skipArr.length()) { skipArr.optString(it) }
                )
            }.getOrElse {
                PackageInstallResult(false, it.message ?: "خطأ في التثبيت")
            }
        }

    suspend fun uninstallProjectPackage(projectDir: File, pkgName: String): PackageInstallResult =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) {
                return@withContext PackageInstallResult(false, "محرك بايثون غير جاهز")
            }
            runCatching {
                val json = runnerModule?.callAttr("uninstall_project_package_json", projectDir.absolutePath, pkgName)?.toString().orEmpty()
                val o = JSONObject(json)
                PackageInstallResult(
                    ok = o.optBoolean("ok", false),
                    message = o.optString("message", "")
                )
            }.getOrElse {
                PackageInstallResult(false, it.message ?: "خطأ في الإزالة")
            }
        }

    suspend fun installRequirementsFile(projectDir: File, projectId: String): PackageInstallResult =
        withContext(Dispatchers.IO) {
            if (!ensureInitialized()) {
                return@withContext PackageInstallResult(false, "محرك بايثون غير جاهز")
            }
            runCatching {
                val json = runnerModule?.callAttr("install_requirements_json", projectDir.absolutePath, projectId)?.toString().orEmpty()
                val o = JSONObject(json)
                val instArr = o.optJSONArray("installed") ?: JSONArray()
                val skipArr = o.optJSONArray("skippedNative") ?: JSONArray()
                PackageInstallResult(
                    ok = o.optBoolean("ok", false),
                    message = o.optString("message", ""),
                    installed = List(instArr.length()) { instArr.optString(it) },
                    skippedNative = List(skipArr.length()) { skipArr.optString(it) }
                )
            }.getOrElse {
                PackageInstallResult(false, it.message ?: "خطأ في تثبيت المتطلبات")
            }
        }

    suspend fun loadSavedLogs(projectId: String) = withContext(Dispatchers.IO) {
        val file = File(logsDir, "$projectId.log")
        if (!file.exists()) return@withContext
        val existing = _logsByProject.value[projectId].orEmpty()
        if (existing.isNotEmpty()) return@withContext
        val tail = runCatching {
            file.useLines(Charsets.UTF_8) { seq ->
                seq.toList().takeLast(250)
            }
        }.getOrDefault(emptyList())
        if (tail.isNotEmpty()) {
            val mapped = tail.map { raw ->
                val isErr = raw.contains("[ERR]")
                val cleaned = raw.replace(" [OUT] ", " ").replace(" [ERR] ", " ")
                ConsoleLine(id = synchronized(this@PyRuntimeManager) { ++lineSeq }, text = cleaned, isError = isErr)
            }
            _logsByProject.update { it + (projectId to mapped) }
        }
    }

    suspend fun clearProjectLogs(projectId: String) = withContext(Dispatchers.IO) {
        runCatching {
            File(logsDir, "$projectId.log").delete()
            File(logsDir, "$projectId.log.old").delete()
        }
        _logsByProject.update { it + (projectId to emptyList()) }
    }

    suspend fun checkSyntax(code: String): SyntaxCheckResult = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            return@withContext SyntaxCheckResult(false, "محرك بايثون غير مهيأ")
        }
        runCatching {
            val json = runnerModule?.callAttr("check_syntax_json", code)?.toString().orEmpty()
            val obj = JSONObject(json)
            SyntaxCheckResult(
                valid = obj.optBoolean("valid", false),
                message = obj.optString("message", ""),
                line = obj.optInt("line", 0)
            )
        }.getOrElse { SyntaxCheckResult(false, it.message ?: "خطأ في الفحص") }
    }

    suspend fun runRepl(code: String): ReplResult = withContext(Dispatchers.IO) {
        if (!ensureInitialized()) {
            return@withContext ReplResult("محرك بايثون غير مهيأ", true)
        }
        runCatching {
            val json = runnerModule?.callAttr("run_repl_command", code)?.toString().orEmpty()
            val obj = JSONObject(json)
            ReplResult(
                output = obj.optString("output", ""),
                isError = obj.optBoolean("isError", false)
            )
        }.getOrElse { ReplResult(it.message ?: "خطأ غير متوقع", true) }
    }

    private fun appendLog(projectId: String, line: String, isError: Boolean) {
        val nextId = synchronized(this) { ++lineSeq }
        _logsByProject.update { map ->
            val current = map[projectId].orEmpty()
            val updated = if (current.size >= maxBufferLines) {
                current.drop(current.size - maxBufferLines + 1) + ConsoleLine(nextId, line, isError)
            } else {
                current + ConsoleLine(nextId, line, isError)
            }
            map + (projectId to updated)
        }
    }

    private fun handleStatusChange(projectId: String, state: String, exitCode: Int, message: String) {
        scope.launch {
            val now = System.currentTimeMillis()
            if (state == "RUNNING") {
                val proj = dao.getProjectById(projectId)
                _runningIds.update { existing ->
                    val prev = existing[projectId]
                    existing + (projectId to RunningProjectMeta(
                        projectId = projectId,
                        startedAt = prev?.startedAt ?: now,
                        entryFile = proj?.entryFile ?: prev?.entryFile ?: "main.py",
                        assignedPort = prev?.assignedPort ?: proj?.assignedPort ?: 0,
                        threadId = prev?.threadId ?: 0L,
                        sectionSlot = prev?.sectionSlot ?: proj?.slotNumber ?: 0,
                        sectionId = prev?.sectionId?.ifBlank { null } ?: proj?.displaySectionId.orEmpty()
                    ))
                }
                dao.updateProjectStatus(projectId, ProjectStatus.RUNNING.name, 0, now)
                return@launch
            }

            _runningIds.update { it - projectId }
            val mappedStatus = if (state == "ERROR") ProjectStatus.ERROR.name else ProjectStatus.STOPPED.name
            dao.updateProjectStatus(projectId, mappedStatus, exitCode, now)

            if (state == "ERROR") {
                val proj = dao.getProjectById(projectId)
                dao.insertAuditLog(
                    AuditLogEntity(
                        source = "LOCAL",
                        level = LogLevel.ERROR.name,
                        message = "توقف ${proj?.name ?: projectId} بسبب خطأ (exit $exitCode)"
                    )
                )
                if (proj != null && proj.autoRestart && !userStoppedSet.contains(projectId)) {
                    val lastTs = lastRestartAt[projectId] ?: 0L
                    if (now - lastTs > 5000L) {
                        lastRestartAt[projectId] = now
                        appendLog(projectId, "⟳ الحارس التلقائي: إعادة التشغيل بعد 3 ثوانٍ...", false)
                        delay(3000L)
                        if (!userStoppedSet.contains(projectId)) {
                            dao.incrementRestartCount(projectId)
                            val projectDir = File(context.filesDir, "pyhost_projects/$projectId")
                            startProject(proj, projectDir)
                        }
                    } else {
                        appendLog(projectId, "⚠ تم إيقاف إعادة التشغيل التلقائي لتجنب حلقة أعطال سريعة.", true)
                    }
                }
            }
        }
    }

    private fun parseRuntimeInfo(json: String): PythonRuntimeInfo {
        return runCatching {
            val obj = JSONObject(json)
            val pkgsArray = obj.optJSONArray("packages") ?: JSONArray()
            val pkgs = buildList {
                for (i in 0 until pkgsArray.length()) {
                    val item = pkgsArray.optJSONObject(i) ?: continue
                    add(InstalledPackage(item.optString("name"), item.optString("version")))
                }
            }
            val portsArray = obj.optJSONArray("claimedPorts") ?: JSONArray()
            val ports = List(portsArray.length()) { portsArray.optInt(it) }
            PythonRuntimeInfo(
                pythonVersion = obj.optString("pythonVersion", "3.11"),
                implementation = obj.optString("implementation", "CPython"),
                machine = obj.optString("machine", "—"),
                cpuCount = obj.optInt("cpuCount", 1),
                activeThreads = obj.optInt("activeThreads", 1),
                packages = pkgs,
                claimedPorts = ports,
                maxConcurrentProjects = obj.optInt("maxConcurrentProjects", 15)
            )
        }.getOrElse { PythonRuntimeInfo() }
    }

    private fun parseArguments(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuote = false
        var quoteChar = '"'
        for (ch in trimmed) {
            when {
                inQuote && ch == quoteChar -> inQuote = false
                !inQuote && (ch == '"' || ch == '\'') -> {
                    inQuote = true
                    quoteChar = ch
                }
                !inQuote && ch.isWhitespace() -> {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current.clear()
                    }
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }
}
