package com.example.pyhost.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PyHostApplication
import com.example.pyhost.data.AuditLogEntity
import com.example.pyhost.data.CryptoHelper
import com.example.pyhost.data.HostingLimits
import com.example.pyhost.data.LogLevel
import com.example.pyhost.data.PyProjectEntity
import com.example.pyhost.data.UserPrefs
import com.example.pyhost.data.VpsAuthType
import com.example.pyhost.data.VpsServerEntity
import com.example.pyhost.engine.ConsoleLine
import com.example.pyhost.engine.FileStorageManager
import com.example.pyhost.engine.InstalledPackage
import com.example.pyhost.engine.LocalFileItem
import com.example.pyhost.engine.PythonRuntimeInfo
import com.example.pyhost.engine.PythonTemplate
import com.example.pyhost.engine.RemoteFileItem
import com.example.pyhost.engine.ReplResult
import com.example.pyhost.engine.RunningProjectMeta
import com.example.pyhost.engine.SshState
import com.example.pyhost.engine.SyntaxCheckResult
import com.example.pyhost.engine.TelegramConnectionTestResult
import com.example.pyhost.engine.TransferProgress
import com.example.pyhost.engine.formatBytes
import com.example.pyhost.service.DeviceMetrics
import com.example.pyhost.service.DeviceTelemetry
import com.example.pyhost.service.PyHostService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class EditorDocument(
    val projectId: String,
    val relativePath: String,
    val fileName: String,
    val absolutePath: String,
    val content: String,
    val syntaxResult: SyntaxCheckResult? = null
)

class PyHostViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PyHostApplication
    private val dao = app.database.dao()
    val fileStorage = app.fileStorage
    val runtimeManager = app.runtimeManager
    val sshManager = app.sshManager
    private val prefsStore = app.prefsStore

    val projects: StateFlow<List<PyProjectEntity>> = dao.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vpsServers: StateFlow<List<VpsServerEntity>> = dao.observeVpsServers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = dao.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prefs: StateFlow<UserPrefs> = prefsStore.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

    val runningProjects: StateFlow<Map<String, RunningProjectMeta>> = runtimeManager.runningProjects
    val logsByProject: StateFlow<Map<String, List<ConsoleLine>>> = runtimeManager.logsByProject
    val runtimeInfo: StateFlow<PythonRuntimeInfo> = runtimeManager.runtimeInfo
    val transferProgress: StateFlow<TransferProgress> = fileStorage.transferProgress
    val sshState: StateFlow<SshState> = sshManager.state
    val serviceRunning: StateFlow<Boolean> = PyHostService.isServiceRunning

    private val _deviceMetrics = MutableStateFlow(DeviceMetrics())
    val deviceMetrics: StateFlow<DeviceMetrics> = _deviceMetrics.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _editorDoc = MutableStateFlow<EditorDocument?>(null)
    val editorDoc: StateFlow<EditorDocument?> = _editorDoc.asStateFlow()

    private val _replHistory = MutableStateFlow<List<Pair<String, ReplResult>>>(emptyList())
    val replHistory: StateFlow<List<Pair<String, ReplResult>>> = _replHistory.asStateFlow()

    private val _projectPackages = MutableStateFlow<List<InstalledPackage>>(emptyList())
    val projectPackages: StateFlow<List<InstalledPackage>> = _projectPackages.asStateFlow()

    private val _isInstallingPackage = MutableStateFlow(false)
    val isInstallingPackage: StateFlow<Boolean> = _isInstallingPackage.asStateFlow()

    private val _tgTestResult = MutableStateFlow<TelegramConnectionTestResult?>(null)
    val tgTestResult: StateFlow<TelegramConnectionTestResult?> = _tgTestResult.asStateFlow()

    private val _isTestingTg = MutableStateFlow(false)
    val isTestingTg: StateFlow<Boolean> = _isTestingTg.asStateFlow()

    private val _messageFlow = MutableStateFlow<String?>(null)
    val messageFlow: StateFlow<String?> = _messageFlow.asStateFlow()

    private var activeUploadJob: Job? = null

    init {
        viewModelScope.launch {
            assignMissingIsolatedSlots()
            runtimeManager.ensureInitialized()
            prefsStore.prefsFlow.collect { p ->
                val effectiveProxy = if (p.proxyEnabled) p.proxyUrl.trim() else ""
                runtimeManager.applyNetworkConfig(
                    proxyUrl = effectiveProxy,
                    telegramApiBaseUrl = p.telegramApiBaseUrl.trim(),
                    forceIpv4 = p.forceIpv4
                )
            }
        }
        viewModelScope.launch {
            while (true) {
                val snap = withContext(Dispatchers.IO) { DeviceTelemetry.snapshot(app) }
                _deviceMetrics.value = snap
                delay(3000)
            }
        }
    }

    private suspend fun assignMissingIsolatedSlots() = withContext(Dispatchers.IO) {
        val all = runCatching { dao.getAllProjectsSnapshot() }.getOrDefault(emptyList())
        val used = all.map { it.slotNumber }.filter { it in 1..HostingLimits.MAX_ISOLATED_SLOTS }.toMutableSet()
        all.filter { it.slotNumber !in 1..HostingLimits.MAX_ISOLATED_SLOTS }.forEach { proj ->
            val next = HostingLimits.findNextFreeSlot(used) ?: return@forEach
            used.add(next)
            val secId = HostingLimits.formatSectionId(next)
            runCatching {
                dao.updateProject(proj.copy(slotNumber = next, isolatedSectionId = secId))
            }
        }
    }

    private suspend fun allocateNextFreeSlotOrNotify(): Int? {
        val all = dao.getAllProjectsSnapshot()
        val next = HostingLimits.findNextFreeSlot(all.map { it.slotNumber })
        if (next == null) {
            postMessage("تم بلوغ الحد الأقصى (${HostingLimits.MAX_ISOLATED_SLOTS} قسم معزول). احذف أحد الأقسام أولاً لإضافة مشروع جديد.")
        }
        return next
    }

    fun consumeMessage() {
        _messageFlow.value = null
    }

    private fun postMessage(msg: String) {
        _messageFlow.value = msg
    }

    fun selectProject(projectId: String?) {
        _selectedProjectId.value = projectId
        if (projectId != null) {
            viewModelScope.launch {
                runtimeManager.loadSavedLogs(projectId)
                refreshProjectPackages(projectId)
            }
        } else {
            _projectPackages.value = emptyList()
        }
    }

    fun refreshProjectPackages(projectId: String) {
        viewModelScope.launch {
            _projectPackages.value = runtimeManager.listProjectPackages(fileStorage.getProjectDir(projectId))
        }
    }

    fun installPackageInProject(projectId: String, pkgSpec: String) {
        if (pkgSpec.isBlank() || _isInstallingPackage.value) return
        viewModelScope.launch {
            _isInstallingPackage.value = true
            try {
                val res = runtimeManager.installProjectPackage(fileStorage.getProjectDir(projectId), pkgSpec)
                _projectPackages.value = runtimeManager.listProjectPackages(fileStorage.getProjectDir(projectId))
                dao.insertAuditLog(
                    AuditLogEntity(
                        source = "LOCAL",
                        level = if (res.ok) LogLevel.SUCCESS.name else LogLevel.WARN.name,
                        message = res.message
                    )
                )
                postMessage(res.message)
            } finally {
                _isInstallingPackage.value = false
            }
        }
    }

    fun uninstallPackageFromProject(projectId: String, pkgName: String) {
        viewModelScope.launch {
            val res = runtimeManager.uninstallProjectPackage(fileStorage.getProjectDir(projectId), pkgName)
            _projectPackages.value = runtimeManager.listProjectPackages(fileStorage.getProjectDir(projectId))
            postMessage(res.message)
        }
    }

    fun toggleForegroundService(enable: Boolean) {
        runCatching {
            if (enable) PyHostService.start(app) else PyHostService.stop(app)
            postMessage(if (enable) "تم تشغيل الخدمة الخلفية الدائمة" else "تم إيقاف الخدمة الخلفية")
        }.onFailure {
            postMessage("تعذّر تغيير حالة الخدمة: ${it.message}")
        }
    }

    fun createProject(
        name: String,
        description: String,
        entryFile: String,
        template: PythonTemplate? = null,
        sectionName: String = template?.sectionName ?: "GENERAL",
        pythonVersion: String = "3.11"
    ) {
        viewModelScope.launch {
            val slotNumber = allocateNextFreeSlotOrNotify() ?: return@launch
            val sectionId = HostingLimits.formatSectionId(slotNumber)
            val sectionLabel = HostingLimits.formatSectionLabel(slotNumber)
            val id = UUID.randomUUID().toString()
            val dir = fileStorage.getProjectDir(id)
            File(dir, ".pyhost_pkgs").mkdirs()
            File(dir, ".pyhost_tmp").mkdirs()
            File(dir, ".pyhost_data").mkdirs()
            val chosenEntry = template?.entryFile ?: entryFile.trim().ifEmpty { "main.py" }
            val chosenPort = template?.localPort ?: 0

            if (template != null) {
                if (template.id == "telegram_guard_pro") {
                    fileStorage.extractAssetZip("guard_bot.zip", dir)
                        .onFailure {
                            fileStorage.deleteProjectDir(id)
                            postMessage("تعذّر فك قالب البوت: ${it.message}")
                            return@launch
                        }
                } else {
                    template.files.forEach { (path, content) ->
                        fileStorage.writeTextFile(File(dir, path), content)
                    }
                }
            } else {
                val starter = """
                    # مشروع معزول: $name ($sectionId)
                    import os, platform
                    print(f"مرحباً من $sectionLabel ($sectionId) في PyHost VPS | Python {platform.python_version()}")
                    print(f"مجلد المشروع المعزول: {os.getcwd()}")
                """.trimIndent()
                fileStorage.writeTextFile(File(dir, chosenEntry), starter)
            }

            val entity = PyProjectEntity(
                id = id,
                name = name.trim().ifEmpty { "مشروع $sectionLabel" },
                description = description.trim(),
                sectionName = sectionName,
                slotNumber = slotNumber,
                isolatedSectionId = sectionId,
                pythonVersion = pythonVersion,
                entryFile = chosenEntry,
                localPort = chosenPort,
                autoRestart = true
            )
            dao.insertProject(entity)
            dao.insertAuditLog(
                AuditLogEntity(
                    source = "LOCAL",
                    level = LogLevel.SUCCESS.name,
                    message = "تم عزل مشروع جديد في $sectionLabel ($sectionId): ${entity.name}"
                )
            )
            _selectedProjectId.value = id
            refreshProjectPackages(id)
            postMessage("تم إنشاء «${entity.name}» معزولاً داخل $sectionLabel ($sectionId)")
        }
    }

    fun quickDeployPyOrZip(
        uri: Uri,
        projectName: String,
        sectionName: String,
        pythonVersion: String,
        autoInstallRequirements: Boolean,
        autoStart: Boolean,
        onProjectOpened: (String) -> Unit
    ) {
        activeUploadJob?.cancel()
        activeUploadJob = viewModelScope.launch {
            val slotNumber = allocateNextFreeSlotOrNotify() ?: return@launch
            val sectionId = HostingLimits.formatSectionId(slotNumber)
            val sectionLabel = HostingLimits.formatSectionLabel(slotNumber)
            val id = UUID.randomUUID().toString()
            val dir = fileStorage.getProjectDir(id)
            File(dir, ".pyhost_pkgs").mkdirs()
            File(dir, ".pyhost_tmp").mkdirs()
            File(dir, ".pyhost_data").mkdirs()
            val (rawFileName, _) = withContext(Dispatchers.IO) { fileStorage.queryFileMeta(uri) }
            val baseName = rawFileName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .ifEmpty { "مشروع $sectionLabel" }
            val finalName = projectName.trim().ifEmpty { baseName }

            val placeholder = PyProjectEntity(
                id = id,
                name = finalName,
                description = "قسم معزول تلقائياً ($sectionId) من $rawFileName",
                sectionName = sectionName,
                slotNumber = slotNumber,
                isolatedSectionId = sectionId,
                pythonVersion = pythonVersion,
                entryFile = "main.py",
                autoRestart = true
            )
            dao.insertProject(placeholder)
            _selectedProjectId.value = id
            onProjectOpened(id)

            val importRes = fileStorage.streamImportUri(
                projectId = id,
                uri = uri,
                targetSubDir = "",
                autoExtractZip = rawFileName.endsWith(".zip", ignoreCase = true)
            )

            importRes.onFailure { err ->
                dao.deleteProjectById(id)
                fileStorage.deleteProjectDir(id)
                if (_selectedProjectId.value == id) _selectedProjectId.value = null
                postMessage("فشل رفع الملف: ${err.message}")
                return@launch
            }

            val detectedEntry = if (rawFileName.endsWith(".py", ignoreCase = true)) {
                importRes.getOrNull()?.name ?: fileStorage.detectBestEntryFile(id)
            } else {
                fileStorage.detectBestEntryFile(id)
            }
            val needsPort = sectionName == "WEB" || fileStorage.detectNeedsWebPort(id, detectedEntry)
            val chosenPort = if (needsPort) 8080 + (slotNumber - 1) else 0

            val updatedProject = placeholder.copy(
                entryFile = detectedEntry,
                localPort = chosenPort
            )
            dao.updateProject(updatedProject)
            dao.insertAuditLog(
                AuditLogEntity(
                    source = "LOCAL",
                    level = LogLevel.SUCCESS.name,
                    message = "عزل ونشر سريع [$sectionId]: $finalName ($detectedEntry)"
                )
            )

            if (autoInstallRequirements && File(dir, "requirements.txt").exists()) {
                postMessage("تم العثور على requirements.txt في $sectionLabel — جارٍ التثبيت المعزول...")
                val reqRes = runtimeManager.installRequirementsFile(dir, id)
                _projectPackages.value = runtimeManager.listProjectPackages(dir)
                postMessage(reqRes.message)
            }

            if (autoStart) {
                runCatching { PyHostService.start(app) }
                runtimeManager.startProject(updatedProject, dir)
                    .onSuccess { assignedPort ->
                        val portNote = if (assignedPort > 0) " • المنفذ: $assignedPort" else ""
                        postMessage("تم عزل «$finalName» في $sectionLabel ($sectionId) وتشغيله$portNote")
                    }
                    .onFailure { err ->
                        postMessage("تم العزل في $sectionLabel ولكن حدث خطأ عند التشغيل: ${err.message}")
                    }
            } else {
                postMessage("تم عزل «$finalName» في $sectionLabel ($sectionId) بنجاح")
            }
        }
    }

    fun quickDeployBatchIsolated(uris: List<Uri>, autoStart: Boolean = false) {
        if (uris.isEmpty()) return
        activeUploadJob?.cancel()
        activeUploadJob = viewModelScope.launch {
            var deployed = 0
            var skippedFull = 0
            var failed = 0
            for (uri in uris) {
                val slotNumber = allocateNextFreeSlotOrNotify()
                if (slotNumber == null) {
                    skippedFull += (uris.size - deployed - failed)
                    break
                }
                val sectionId = HostingLimits.formatSectionId(slotNumber)
                val sectionLabel = HostingLimits.formatSectionLabel(slotNumber)
                val id = UUID.randomUUID().toString()
                val dir = fileStorage.getProjectDir(id)
                File(dir, ".pyhost_pkgs").mkdirs()
                File(dir, ".pyhost_tmp").mkdirs()
                File(dir, ".pyhost_data").mkdirs()
                val (rawFileName, _) = withContext(Dispatchers.IO) { fileStorage.queryFileMeta(uri) }
                val baseName = rawFileName
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                    .replace('-', ' ')
                    .trim()
                    .ifEmpty { "مشروع $sectionLabel" }
                val inferredCategory = when {
                    rawFileName.contains("bot", ignoreCase = true) -> "BOTS"
                    rawFileName.contains("web", ignoreCase = true) ||
                        rawFileName.contains("flask", ignoreCase = true) ||
                        rawFileName.contains("api", ignoreCase = true) -> "WEB"
                    else -> "GENERAL"
                }

                val importRes = fileStorage.streamImportUri(
                    projectId = id,
                    uri = uri,
                    targetSubDir = "",
                    autoExtractZip = rawFileName.endsWith(".zip", ignoreCase = true)
                )
                if (importRes.isFailure) {
                    fileStorage.deleteProjectDir(id)
                    failed++
                    continue
                }

                val detectedEntry = if (rawFileName.endsWith(".py", ignoreCase = true)) {
                    importRes.getOrNull()?.name ?: fileStorage.detectBestEntryFile(id)
                } else {
                    fileStorage.detectBestEntryFile(id)
                }
                val needsPort = inferredCategory == "WEB" || fileStorage.detectNeedsWebPort(id, detectedEntry)
                val chosenPort = if (needsPort) 8080 + (slotNumber - 1) else 0
                val entity = PyProjectEntity(
                    id = id,
                    name = baseName,
                    description = "قسم معزول تلقائياً ($sectionId) من $rawFileName",
                    sectionName = inferredCategory,
                    slotNumber = slotNumber,
                    isolatedSectionId = sectionId,
                    pythonVersion = "3.11",
                    entryFile = detectedEntry,
                    localPort = chosenPort,
                    autoRestart = true
                )
                dao.insertProject(entity)
                deployed++

                if (File(dir, "requirements.txt").exists()) {
                    runtimeManager.installRequirementsFile(dir, id)
                }
                if (autoStart) {
                    runCatching { PyHostService.start(app) }
                    runtimeManager.startProject(entity, dir)
                }
            }
            if (deployed > 0) {
                dao.insertAuditLog(
                    AuditLogEntity(
                        source = "LOCAL",
                        level = LogLevel.SUCCESS.name,
                        message = "رفع دفعي معزول: تم توزيع $deployed مشروع في أقسام مستقلة"
                    )
                )
            }
            val summary = buildString {
                append("تم عزل $deployed مشروع في أقسام مستقلة")
                if (failed > 0) append(" • فشل $failed")
                if (skippedFull > 0) append(" • تم تخطي $skippedFull لامتلاء الـ${HostingLimits.MAX_ISOLATED_SLOTS} قسم")
            }
            postMessage(summary)
        }
    }

    fun installProjectRequirements(projectId: String) {
        viewModelScope.launch {
            _isInstallingPackage.value = true
            try {
                val dir = fileStorage.getProjectDir(projectId)
                val res = runtimeManager.installRequirementsFile(dir, projectId)
                _projectPackages.value = runtimeManager.listProjectPackages(dir)
                postMessage(res.message)
            } finally {
                _isInstallingPackage.value = false
            }
        }
    }

    fun startAllProjects() {
        viewModelScope.launch {
            runCatching { PyHostService.start(app) }
            val stopped = projects.value
                .filter { !runningProjects.value.containsKey(it.id) }
                .take((HostingLimits.MAX_ISOLATED_SLOTS - runningProjects.value.size).coerceAtLeast(0))
            if (stopped.isEmpty()) {
                postMessage(
                    if (runningProjects.value.size >= HostingLimits.MAX_ISOLATED_SLOTS) {
                        "جميع الأقسام المعزولة الـ${HostingLimits.MAX_ISOLATED_SLOTS} تعمل الآن"
                    } else {
                        "جميع المشاريع تعمل بالفعل"
                    }
                )
                return@launch
            }
            var startedCount = 0
            stopped.forEach { proj ->
                val res = runtimeManager.startProject(proj, fileStorage.getProjectDir(proj.id))
                if (res.isSuccess) startedCount++
            }
            postMessage("تم تشغيل $startedCount قسم معزول بالتوازي (إجمالي النشط: ${runningProjects.value.size}/${HostingLimits.MAX_ISOLATED_SLOTS})")
        }
    }

    fun updateProjectConfig(project: PyProjectEntity) {
        viewModelScope.launch {
            dao.updateProject(project)
            postMessage("تم حفظ إعدادات المشروع")
        }
    }

    fun deleteProject(project: PyProjectEntity) {
        viewModelScope.launch {
            if (runningProjects.value.containsKey(project.id)) {
                runtimeManager.stopProject(project.id, project.name)
            }
            fileStorage.deleteProjectDir(project.id)
            runtimeManager.clearProjectLogs(project.id)
            dao.deleteProjectById(project.id)
            if (_selectedProjectId.value == project.id) {
                _selectedProjectId.value = null
            }
            dao.insertAuditLog(
                AuditLogEntity(
                    source = "LOCAL",
                    level = LogLevel.WARN.name,
                    message = "تم حذف المشروع: ${project.name}"
                )
            )
            postMessage("تم حذف المشروع وملفاته")
        }
    }

    fun startProject(project: PyProjectEntity) {
        viewModelScope.launch {
            // Ensure foreground service is running so script stays alive when minimized
            runCatching { PyHostService.start(app) }
            val dir = fileStorage.getProjectDir(project.id)
            val result = runtimeManager.startProject(project, dir)
            result.onSuccess {
                postMessage("بدأ تشغيل «${project.name}»")
            }.onFailure {
                postMessage("خطأ في التشغيل: ${it.message}")
            }
        }
    }

    fun stopProject(project: PyProjectEntity) {
        viewModelScope.launch {
            runtimeManager.stopProject(project.id, project.name)
            postMessage("تم إيقاف «${project.name}»")
        }
    }

    fun restartProject(project: PyProjectEntity) {
        viewModelScope.launch {
            runCatching { PyHostService.start(app) }
            val dir = fileStorage.getProjectDir(project.id)
            runtimeManager.restartProject(project, dir)
                .onSuccess { postMessage("تمت إعادة تشغيل «${project.name}»") }
                .onFailure { postMessage("تعذّرت إعادة التشغيل: ${it.message}") }
        }
    }

    fun stopAllProjects() {
        viewModelScope.launch {
            runtimeManager.stopAllProjects()
            postMessage("تم إيقاف جميع المشاريع الجارية")
        }
    }

    fun clearProjectLogs(projectId: String) {
        viewModelScope.launch {
            runtimeManager.clearProjectLogs(projectId)
            postMessage("تم مسح السجلات")
        }
    }

    fun importFilesToProject(
        projectId: String,
        uris: List<Uri>,
        subDir: String = "",
        autoExtractZip: Boolean = true,
        onComplete: () -> Unit = {}
    ) {
        if (uris.isEmpty()) return
        activeUploadJob?.cancel()
        activeUploadJob = viewModelScope.launch {
            var successCount = 0
            var totalBytes = 0L
            for (uri in uris) {
                val res = fileStorage.streamImportUri(projectId, uri, subDir, autoExtractZip)
                res.onSuccess { item ->
                    successCount++
                    totalBytes += item.sizeBytes
                }.onFailure { err ->
                    postMessage("فشل رفع ملف: ${err.message}")
                }
            }
            if (successCount > 0) {
                dao.insertAuditLog(
                    AuditLogEntity(
                        source = "LOCAL",
                        level = LogLevel.SUCCESS.name,
                        message = "تم رفع $successCount ملف (${formatBytes(totalBytes)}) بالبث المتدفق"
                    )
                )
                postMessage("تم رفع $successCount ملف بنجاح (${formatBytes(totalBytes)})")
            }
            onComplete()
        }
    }

    fun cancelLocalUpload() {
        activeUploadJob?.cancel()
        postMessage("تم إلغاء عملية الرفع")
    }

    fun createFile(projectId: String, subDir: String, name: String, onDone: () -> Unit) {
        viewModelScope.launch {
            fileStorage.createNewFile(projectId, subDir, name)
                .onSuccess {
                    postMessage("تم إنشاء الملف $name")
                    onDone()
                }
                .onFailure { postMessage(it.message ?: "تعذّر إنشاء الملف") }
        }
    }

    fun createFolder(projectId: String, subDir: String, name: String, onDone: () -> Unit) {
        viewModelScope.launch {
            fileStorage.createNewFolder(projectId, subDir, name)
                .onSuccess {
                    postMessage("تم إنشاء المجلد $name")
                    onDone()
                }
                .onFailure { postMessage(it.message ?: "تعذّر إنشاء المجلد") }
        }
    }

    fun deleteFileItem(projectId: String, item: LocalFileItem, onDone: () -> Unit) {
        viewModelScope.launch {
            fileStorage.deleteItem(projectId, item.relativePath)
                .onSuccess {
                    postMessage("تم حذف ${item.name}")
                    onDone()
                }
                .onFailure { postMessage(it.message ?: "تعذّر الحذف") }
        }
    }

    fun extractZipFile(projectId: String, item: LocalFileItem, destSubDir: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val zipFile = File(item.absolutePath)
            val dest = fileStorage.getFile(projectId, destSubDir) ?: fileStorage.getProjectDir(projectId)
            fileStorage.extractZipSafely(zipFile, dest)
                .onSuccess { count ->
                    postMessage("تم فك ضغط $count ملف بنجاح")
                    onDone()
                }
                .onFailure { postMessage("فشل فك الضغط: ${it.message}") }
        }
    }

    fun exportAndShareProject(project: PyProjectEntity) {
        viewModelScope.launch {
            fileStorage.exportProjectToZip(project.id, project.name)
                .onSuccess { zip ->
                    val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", zip)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching {
                        app.startActivity(Intent.createChooser(intent, "تصدير نسخة احتياطية").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure {
                        postMessage("تم إنشاء الأرشيف في ${zip.name}")
                    }
                }
                .onFailure { postMessage("تعذّر التصدير: ${it.message}") }
        }
    }

    fun shareSingleFile(file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(Intent.createChooser(intent, "مشاركة الملف").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(app, "تعذّرت مشاركة الملف", Toast.LENGTH_SHORT).show()
        }
    }

    fun openFileInEditor(projectId: String, item: LocalFileItem) {
        viewModelScope.launch {
            val file = File(item.absolutePath)
            fileStorage.readTextFileSafely(file)
                .onSuccess { content ->
                    _editorDoc.value = EditorDocument(
                        projectId = projectId,
                        relativePath = item.relativePath,
                        fileName = item.name,
                        absolutePath = item.absolutePath,
                        content = content
                    )
                }
                .onFailure {
                    postMessage(it.message ?: "تعذّر فتح الملف")
                }
        }
    }

    fun updateEditorContent(newContent: String) {
        _editorDoc.value = _editorDoc.value?.copy(content = newContent, syntaxResult = null)
    }

    fun checkEditorSyntax() {
        val doc = _editorDoc.value ?: return
        viewModelScope.launch {
            val result = runtimeManager.checkSyntax(doc.content)
            _editorDoc.value = _editorDoc.value?.copy(syntaxResult = result)
            postMessage(result.message)
        }
    }

    fun saveEditorDocument() {
        val doc = _editorDoc.value ?: return
        viewModelScope.launch {
            fileStorage.writeTextFile(File(doc.absolutePath), doc.content)
                .onSuccess {
                    if (doc.fileName.endsWith(".py", ignoreCase = true)) {
                        val check = runtimeManager.checkSyntax(doc.content)
                        _editorDoc.value = _editorDoc.value?.copy(syntaxResult = check)
                    }
                    postMessage("تم حفظ الملف ${doc.fileName}")
                }
                .onFailure {
                    postMessage("فشل الحفظ: ${it.message}")
                }
        }
    }

    fun closeEditor() {
        _editorDoc.value = null
    }

    fun runReplCommand(code: String) {
        viewModelScope.launch {
            val result = runtimeManager.runRepl(code)
            _replHistory.value = (_replHistory.value + (code to result)).takeLast(40)
        }
    }

    fun clearRepl() {
        _replHistory.value = emptyList()
    }

    // VPS SSH/SFTP Management
    fun saveVpsServer(
        existingId: String? = null,
        label: String,
        host: String,
        port: Int,
        username: String,
        authType: VpsAuthType,
        plainSecret: String,
        remoteWorkDir: String,
        notes: String
    ) {
        viewModelScope.launch {
            val encrypted = withContext(Dispatchers.Default) {
                if (plainSecret.isNotEmpty()) CryptoHelper.encrypt(plainSecret) else ""
            }
            val server = VpsServerEntity(
                id = existingId ?: UUID.randomUUID().toString(),
                label = label.trim().ifEmpty { host.trim() },
                host = host.trim(),
                port = port.coerceIn(1, 65535),
                username = username.trim().ifEmpty { "root" },
                authType = authType.name,
                encryptedSecret = encrypted,
                remoteWorkDir = remoteWorkDir.trim().ifEmpty { "~" },
                notes = notes.trim()
            )
            dao.insertVpsServer(server)
            dao.insertAuditLog(
                AuditLogEntity(
                    source = "VPS",
                    level = LogLevel.INFO.name,
                    message = "تم حفظ ملف سيرفر VPS: ${server.label} (${server.host})"
                )
            )
            postMessage("تم حفظ بيانات السيرفر «${server.label}» بأمان")
        }
    }

    fun deleteVpsServer(server: VpsServerEntity) {
        viewModelScope.launch {
            if (sshState.value.connectedServer?.id == server.id) {
                withContext(Dispatchers.IO) { sshManager.disconnect() }
            }
            dao.deleteVpsServer(server)
            postMessage("تم حذف السيرفر «${server.label}»")
        }
    }

    fun connectVps(server: VpsServerEntity) {
        viewModelScope.launch {
            val res = sshManager.connect(server)
            res.onSuccess {
                dao.touchVpsServer(server.id, System.currentTimeMillis())
                dao.insertAuditLog(
                    AuditLogEntity(
                        source = "VPS",
                        level = LogLevel.SUCCESS.name,
                        message = "اتصال SSH ناجح مع ${server.label} (${server.host})"
                    )
                )
                postMessage("تم الاتصال بالسيرفر ${server.label}")
            }.onFailure { err ->
                dao.insertAuditLog(
                    AuditLogEntity(
                        source = "VPS",
                        level = LogLevel.ERROR.name,
                        message = "فشل اتصال SSH مع ${server.label}: ${err.message}"
                    )
                )
                postMessage("فشل الاتصال: ${err.message}")
            }
        }
    }

    fun disconnectVps() {
        viewModelScope.launch(Dispatchers.IO) {
            sshManager.disconnect()
            postMessage("تم قطع اتصال SSH")
        }
    }

    fun runSshCommand(cmd: String) {
        viewModelScope.launch {
            sshManager.runCommand(cmd)
        }
    }

    fun refreshRemoteMetrics() {
        viewModelScope.launch {
            sshManager.refreshRemoteMetrics()
        }
    }

    fun browseRemoteDir(path: String) {
        viewModelScope.launch {
            sshManager.listRemoteDirectory(path)
        }
    }

    fun uploadToVps(uris: List<Uri>, remoteDir: String) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            for (uri in uris) {
                sshManager.uploadUriViaSftp(uri, remoteDir)
                    .onSuccess { count++ }
                    .onFailure { postMessage("فشل الرفع: ${it.message}") }
            }
            if (count > 0) postMessage("تم رفع $count ملف إلى VPS بنجاح")
        }
    }

    fun cancelVpsUpload() {
        sshManager.cancelUpload()
    }

    fun createRemoteFolder(folderName: String) {
        viewModelScope.launch {
            sshManager.createRemoteFolder(sshState.value.currentRemoteDir, folderName)
                .onSuccess { postMessage("تم إنشاء المجلد البعيد") }
                .onFailure { postMessage("فشل إنشاء المجلد: ${it.message}") }
        }
    }

    fun deleteRemoteItem(item: RemoteFileItem) {
        viewModelScope.launch {
            sshManager.deleteRemoteItem(item)
                .onSuccess { postMessage("تم حذف ${item.name}") }
                .onFailure { postMessage("فشل الحذف: ${it.message}") }
        }
    }

    // Preferences & Maintenance
    fun setDarkTheme(enabled: Boolean) = viewModelScope.launch { prefsStore.setDarkTheme(enabled) }
    fun setWakeLock(enabled: Boolean) = viewModelScope.launch { prefsStore.setWakeLock(enabled) }
    fun setWifiLock(enabled: Boolean) = viewModelScope.launch { prefsStore.setWifiLock(enabled) }
    fun setAutoStartOnBoot(enabled: Boolean) = viewModelScope.launch { prefsStore.setAutoStartOnBoot(enabled) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { prefsStore.setKeepScreenOn(enabled) }
    fun setTerminalFontSize(sizeSp: Int) = viewModelScope.launch { prefsStore.setTerminalFontSize(sizeSp) }
    fun saveNetworkBypass(
        proxyEnabled: Boolean,
        proxyUrl: String,
        telegramApiBaseUrl: String,
        forceIpv4: Boolean
    ) {
        viewModelScope.launch {
            prefsStore.setNetworkBypass(proxyEnabled, proxyUrl, telegramApiBaseUrl, forceIpv4)
            runtimeManager.applyNetworkConfig(
                proxyUrl = if (proxyEnabled) proxyUrl.trim() else "",
                telegramApiBaseUrl = telegramApiBaseUrl.trim(),
                forceIpv4 = forceIpv4
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    source = "SYSTEM",
                    level = LogLevel.INFO.name,
                    message = "تم تحديث إعدادات تجاوز حظر تليجرام (IPv4=${if (forceIpv4) "ON" else "OFF"}, بروكسي=${if (proxyEnabled && proxyUrl.isNotBlank()) "ON" else "OFF"}, وسيط=${if (telegramApiBaseUrl.isNotBlank()) "ON" else "OFF"})"
                )
            )
            postMessage("تم حفظ وتطبيق إعدادات الشبكة وتجاوز الحظر على جميع البوتات")
        }
    }

    fun testTelegramConnection(
        proxyEnabled: Boolean,
        proxyUrl: String,
        telegramApiBaseUrl: String,
        forceIpv4: Boolean
    ) {
        if (_isTestingTg.value) return
        viewModelScope.launch {
            _isTestingTg.value = true
            try {
                val res = runtimeManager.testTelegramConnection(
                    proxyUrl = if (proxyEnabled) proxyUrl.trim() else "",
                    telegramApiBaseUrl = telegramApiBaseUrl.trim(),
                    forceIpv4 = forceIpv4
                )
                _tgTestResult.value = res
                postMessage(res.message)
            } finally {
                _isTestingTg.value = false
            }
        }
    }
    fun refreshRuntimeInfo() = viewModelScope.launch { runtimeManager.refreshRuntimeInfo() }
    fun clearAuditLogs() = viewModelScope.launch {
        dao.clearAuditLogs()
        postMessage("تم مسح سجل العمليات")
    }

    fun openLocalPortInBrowser(port: Int) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("http://127.0.0.1:$port"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(intent)
        }.onFailure {
            postMessage("تعذّر فتح المتصفح للمنفذ $port")
        }
    }

    fun getProjectStorageSummary(projectId: String): Pair<Int, Long> {
        val dir = fileStorage.getProjectDir(projectId)
        return fileStorage.countFiles(dir) to fileStorage.calculateDirectorySize(dir)
    }

    fun listProjectFiles(projectId: String, subDir: String): List<LocalFileItem> =
        fileStorage.listFiles(projectId, subDir)

    fun listPythonEntries(projectId: String): List<String> =
        fileStorage.findPythonEntryFiles(projectId)
}
