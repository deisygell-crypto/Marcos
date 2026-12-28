package com.example.moodapk.ui

import android.app.Application
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MoodApkApp
import com.example.moodapk.data.BuilderSettings
import com.example.moodapk.engine.BuildConfigParams
import com.example.moodapk.engine.BuildLogAnalyzer
import com.example.moodapk.engine.ProjectInspector
import com.example.moodapk.engine.WorkflowGenerator
import com.example.moodapk.model.AndroidPermOption
import com.example.moodapk.model.BuildRecord
import com.example.moodapk.model.GitHubRepoItem
import com.example.moodapk.model.ProjectInspectionResult
import com.example.moodapk.model.ProjectLanguage
import com.example.moodapk.model.StarterTemplate
import com.example.moodapk.model.WorkflowStepInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

data class LiveBuildUiState(
    val activeRecord: BuildRecord? = null,
    val phaseLabelAr: String = "",
    val uploadDone: Int = 0,
    val uploadTotal: Int = 0,
    val steps: List<WorkflowStepInfo> = emptyList(),
    val primaryJobId: Long = 0L,
    val rawLogTail: String = "",
    val isPolling: Boolean = false,
    val isDownloadingApk: Boolean = false,
    val isFetchingLog: Boolean = false
)

class MoodApkViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MoodApkApp
    private val prefs = app.prefsStore
    private val github = app.githubClient

    val settings: StateFlow<BuilderSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuilderSettings())

    // GitHub Account tab
    private val _tokenInput = MutableStateFlow("")
    val tokenInput: StateFlow<String> = _tokenInput.asStateFlow()

    private val _isVerifyingToken = MutableStateFlow(false)
    val isVerifyingToken: StateFlow<Boolean> = _isVerifyingToken.asStateFlow()

    private val _userRepos = MutableStateFlow<List<GitHubRepoItem>>(emptyList())
    val userRepos: StateFlow<List<GitHubRepoItem>> = _userRepos.asStateFlow()

    private val _isLoadingRepos = MutableStateFlow(false)
    val isLoadingRepos: StateFlow<Boolean> = _isLoadingRepos.asStateFlow()

    // New Build tab
    private val _inspection = MutableStateFlow<ProjectInspectionResult?>(null)
    val inspection: StateFlow<ProjectInspectionResult?> = _inspection.asStateFlow()

    private val _isInspecting = MutableStateFlow(false)
    val isInspecting: StateFlow<Boolean> = _isInspecting.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(ProjectLanguage.WEB_HTML)
    val selectedLanguage: StateFlow<ProjectLanguage> = _selectedLanguage.asStateFlow()

    private val _appName = MutableStateFlow("")
    val appName: StateFlow<String> = _appName.asStateFlow()

    private val _packageName = MutableStateFlow("com.mood.myapp")
    val packageName: StateFlow<String> = _packageName.asStateFlow()

    private val _versionName = MutableStateFlow("1.0.0")
    val versionName: StateFlow<String> = _versionName.asStateFlow()

    private val _repoName = MutableStateFlow("")
    val repoName: StateFlow<String> = _repoName.asStateFlow()

    private val _isPrivateRepo = MutableStateFlow(true)
    val isPrivateRepo: StateFlow<Boolean> = _isPrivateRepo.asStateFlow()

    private val _minSdk = MutableStateFlow(24)
    val minSdk: StateFlow<Int> = _minSdk.asStateFlow()

    private val _universalAbis = MutableStateFlow(true)
    val universalAbis: StateFlow<Boolean> = _universalAbis.asStateFlow()

    private val _selectedPermissions = MutableStateFlow(
        setOf(AndroidPermOption.INTERNET, AndroidPermOption.ACCESS_NETWORK_STATE)
    )
    val selectedPermissions: StateFlow<Set<AndroidPermOption>> = _selectedPermissions.asStateFlow()

    private val _customIconBytes = MutableStateFlow<ByteArray?>(null)
    val customIconBytes: StateFlow<ByteArray?> = _customIconBytes.asStateFlow()

    private val _customIconLabel = MutableStateFlow("")
    val customIconLabel: StateFlow<String> = _customIconLabel.asStateFlow()

    private val _isStartingBuild = MutableStateFlow(false)
    val isStartingBuild: StateFlow<Boolean> = _isStartingBuild.asStateFlow()

    // Live Build Monitor
    private val _live = MutableStateFlow(LiveBuildUiState())
    val live: StateFlow<LiveBuildUiState> = _live.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private val _openLiveTabEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val openLiveTabEvent: SharedFlow<Unit> = _openLiveTabEvent.asSharedFlow()

    private var monitorJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = prefs.settingsFlow.first()
            if (saved.githubToken.isNotBlank()) _tokenInput.value = saved.githubToken
            _isPrivateRepo.value = saved.defaultPrivateRepos
            _minSdk.value = saved.defaultMinSdk
            _universalAbis.value = saved.universalAbis
            saved.buildHistory.firstOrNull()?.let { latest ->
                _live.value = LiveBuildUiState(
                    activeRecord = latest,
                    phaseLabelAr = statusLabel(latest.status, latest.conclusion)
                )
            }
        }
    }

    override fun onCleared() {
        monitorJob?.cancel()
        super.onCleared()
    }

    // ---- GitHub Account ----

    fun onTokenChange(value: String) {
        _tokenInput.value = value.trim()
    }

    fun verifyAndSaveToken() {
        val token = _tokenInput.value.trim()
        if (token.isEmpty()) {
            _snackbar.tryEmit("الصق توكن GitHub أولاً")
            return
        }
        viewModelScope.launch {
            _isVerifyingToken.value = true
            github.verifyToken(token)
                .onSuccess { info ->
                    prefs.saveGitHubAccount(token, info.login, info.name, info.scopes)
                    val scopeWarn = if (info.scopes.isNotEmpty() && "repo" !in info.scopes) {
                        " (تنبيه: تأكد من تفعيل صلاحية repo)"
                    } else ""
                    _snackbar.tryEmit("تم ربط حساب GitHub بنجاح: @${info.login}$scopeWarn")
                    loadUserRepos()
                }
                .onFailure { err ->
                    _snackbar.tryEmit(err.message ?: "تعذر التحقق من التوكن")
                }
            _isVerifyingToken.value = false
        }
    }

    fun disconnectGitHub() {
        monitorJob?.cancel()
        viewModelScope.launch {
            prefs.clearGitHubAccount()
            _tokenInput.value = ""
            _userRepos.value = emptyList()
            _snackbar.tryEmit("تم فصل حساب GitHub وحذف التوكن من الهاتف")
        }
    }

    fun saveDefaultSettings(isPrivate: Boolean, minSdk: Int, universalAbis: Boolean) {
        _isPrivateRepo.value = isPrivate
        _minSdk.value = minSdk
        _universalAbis.value = universalAbis
        viewModelScope.launch {
            prefs.saveDefaults(isPrivate, minSdk, universalAbis)
            _snackbar.tryEmit("تم حفظ الإعدادات الافتراضية")
        }
    }

    fun loadUserRepos() {
        val token = settings.value.githubToken.ifBlank { _tokenInput.value.trim() }
        if (token.isBlank()) {
            _snackbar.tryEmit("اربط حساب GitHub أولاً لعرض المستودعات")
            return
        }
        viewModelScope.launch {
            _isLoadingRepos.value = true
            github.listUserRepos(token)
                .onSuccess { repos -> _userRepos.value = repos }
                .onFailure { err -> _snackbar.tryEmit(err.message ?: "تعذر جلب المستودعات") }
            _isLoadingRepos.value = false
        }
    }

    // ---- Project Inspection & Form ----

    fun onZipSelected(uri: Uri) {
        viewModelScope.launch {
            _isInspecting.value = true
            ProjectInspector.inspectZip(app, uri)
                .onSuccess { result ->
                    applyInspection(result, null)
                    _snackbar.tryEmit("تم فحص المشروع: ${result.detectedLanguage.labelAr} (${result.files.size} ملف)")
                }
                .onFailure { err ->
                    _snackbar.tryEmit(err.message ?: "تعذر قراءة ملف ZIP")
                }
            _isInspecting.value = false
        }
    }

    fun loadStarter(template: StarterTemplate) {
        val res = ProjectInspector.loadStarterTemplate(template)
        applyInspection(res, template)
        _snackbar.tryEmit("تم تحميل القالب الجاهز: ${template.titleAr}")
    }

    private fun applyInspection(result: ProjectInspectionResult, template: StarterTemplate?) {
        _inspection.value = result
        _selectedLanguage.value = result.detectedLanguage
        if (template != null) {
            _appName.value = template.defaultAppName
            _packageName.value = template.defaultPackage
            _repoName.value = "mood-apk-${template.id.removePrefix("starter_")}-${System.currentTimeMillis() % 10000}"
        } else {
            val baseName = result.sourceLabel.substringBeforeLast('.').trim()
            if (_appName.value.isBlank()) _appName.value = baseName.ifBlank { "تطبيقي" }
            val slug = baseName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "app" }
            if (_repoName.value.isBlank()) _repoName.value = "mood-$slug-${System.currentTimeMillis() % 1000}"
            val pkgSlug = slug.replace("-", "").take(16).ifBlank { "myapp" }
            if (_packageName.value == "com.mood.myapp") _packageName.value = "com.mood.$pkgSlug"
        }
    }

    fun clearInspection() {
        _inspection.value = null
    }

    fun onLanguageChange(lang: ProjectLanguage) { _selectedLanguage.value = lang }
    fun onAppNameChange(v: String) { _appName.value = v.take(30) }
    fun onPackageNameChange(v: String) { _packageName.value = v.trim().lowercase() }
    fun onVersionNameChange(v: String) { _versionName.value = v.trim().take(16) }
    fun onRepoNameChange(v: String) { _repoName.value = v.trim().replace(" ", "-") }
    fun onPrivateToggle(v: Boolean) { _isPrivateRepo.value = v }
    fun onMinSdkChange(v: Int) { _minSdk.value = v.coerceIn(21, 31) }
    fun onUniversalAbisToggle(v: Boolean) { _universalAbis.value = v }

    fun togglePermission(perm: AndroidPermOption) {
        val current = _selectedPermissions.value.toMutableSet()
        if (!current.add(perm)) current.remove(perm)
        _selectedPermissions.value = current
    }

    fun onIconSelected(uri: Uri) {
        viewModelScope.launch {
            val pngBytes = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
                        val scaled = Bitmap.createScaledBitmap(bmp, 256, 256, true)
                        ByteArrayOutputStream().use { bos ->
                            scaled.compress(Bitmap.CompressFormat.PNG, 95, bos)
                            bos.toByteArray()
                        }
                    }
                }.getOrNull()
            }
            if (pngBytes != null) {
                _customIconBytes.value = pngBytes
                _customIconLabel.value = "تم اختيار الأيقونة (256×256 PNG)"
                _snackbar.tryEmit("تم تجهيز أيقونة التطبيق بنجاح!")
            } else {
                _snackbar.tryEmit("تعذر قراءة صورة الأيقونة المختارة")
            }
        }
    }

    fun clearIcon() {
        _customIconBytes.value = null
        _customIconLabel.value = ""
    }

    // ---- Real GitHub Repo Creation + Atomic Commit + Actions Monitoring ----

    fun startNewBuild() {
        if (_isStartingBuild.value) return
        val s = settings.value
        val token = s.githubToken.trim()
        if (token.isEmpty()) {
            _snackbar.tryEmit("اربط حساب GitHub Token أولاً من تبويب «الحساب»")
            return
        }
        val insp = _inspection.value
        if (insp == null) {
            _snackbar.tryEmit("اختر ملف مشروع ZIP أو قالباً جاهزاً أولاً")
            return
        }
        val cleanAppName = _appName.value.trim()
        if (cleanAppName.isEmpty()) {
            _snackbar.tryEmit("أدخل اسم التطبيق")
            return
        }
        val safePkg = WorkflowGenerator.sanitizePackageName(_packageName.value)
        if (!safePkg.contains(".")) {
            _snackbar.tryEmit("اسم الحزمة يجب أن يكون بصيغة: com.example.app")
            return
        }
        val cleanRepo = _repoName.value.trim().lowercase()
            .replace(Regex("[^a-z0-9._-]"), "-")
            .trim('-')
            .ifBlank { "mood-apk-${System.currentTimeMillis() % 100000}" }
        val cleanVersion = _versionName.value.trim().ifBlank { "1.0.0" }
        val lang = _selectedLanguage.value

        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            _isStartingBuild.value = true
            _openLiveTabEvent.tryEmit(Unit)
            _live.value = LiveBuildUiState(phaseLabelAr = "جاري إنشاء مستودع GitHub جديد: $cleanRepo ...")

            val repo = github.createRepository(
                token = token,
                repoName = cleanRepo,
                description = "Built with صانع تطبيقات (Mood APK) — $cleanAppName ($safePkg)",
                isPrivate = _isPrivateRepo.value
            ).getOrElse { err ->
                _isStartingBuild.value = false
                _live.value = LiveBuildUiState(phaseLabelAr = "فشل إنشاء المستودع", rawLogTail = err.message.orEmpty())
                _snackbar.tryEmit(err.message ?: "تعذر إنشاء مستودع GitHub")
                return@launch
            }

            val owner = repo.fullName.substringBefore('/')
            var record = BuildRecord(
                appName = cleanAppName,
                packageName = safePkg,
                versionName = cleanVersion,
                language = lang,
                repoOwner = owner,
                repoName = repo.name,
                repoUrl = repo.htmlUrl,
                branch = repo.defaultBranch,
                isPrivate = repo.isPrivate,
                status = "uploading"
            )
            prefs.upsertBuildRecord(record)
            _live.value = LiveBuildUiState(activeRecord = record, phaseLabelAr = "جاري تجهيز ملفات البناء وخط GitHub Actions...")

            val cfg = BuildConfigParams(
                appName = cleanAppName,
                packageName = safePkg,
                versionName = cleanVersion,
                versionCode = 1,
                minSdk = _minSdk.value,
                universalAbis = _universalAbis.value,
                permissions = _selectedPermissions.value,
                language = lang,
                customIconPng = _customIconBytes.value
            )
            val bundle = withContext(Dispatchers.Default) {
                WorkflowGenerator.buildProjectBundle(insp, cfg)
            }

            _live.value = _live.value.copy(
                phaseLabelAr = "جاري رفع ${bundle.size} ملف إلى المستودع...",
                uploadDone = 0,
                uploadTotal = bundle.size
            )

            // Wait slightly so GitHub initializes the empty branch ref cleanly
            delay(1500)

            github.pushFilesCommit(
                token = token,
                owner = owner,
                repo = repo.name,
                branch = repo.defaultBranch,
                files = bundle,
                commitMessage = "Initial commit by Mood APK: $cleanAppName ($safePkg)",
                onProgress = { done, total ->
                    _live.value = _live.value.copy(
                        uploadDone = done,
                        uploadTotal = total,
                        phaseLabelAr = "جاري رفع الملفات ($done / $total)..."
                    )
                }
            ).onFailure { err ->
                record = record.copy(status = "error", errorSummaryAr = err.message ?: "فشل رفع الملفات")
                prefs.upsertBuildRecord(record)
                _live.value = LiveBuildUiState(
                    activeRecord = record,
                    phaseLabelAr = "فشل رفع المشروع إلى GitHub",
                    rawLogTail = err.message.orEmpty()
                )
                _isStartingBuild.value = false
                _snackbar.tryEmit(err.message ?: "فشل رفع المشروع")
                return@launch
            }

            record = record.copy(status = "queued")
            prefs.upsertBuildRecord(record)
            _isStartingBuild.value = false
            _live.value = LiveBuildUiState(
                activeRecord = record,
                phaseLabelAr = "تم الرفع بنجاح! بانتظار بدء GitHub Actions...",
                isPolling = true
            )
            _snackbar.tryEmit("تم إنشاء ${repo.fullName} وبدء بناء الـ APK!")
            pollBuildRun(token, record)
        }
    }

    fun monitorRecord(record: BuildRecord) {
        val token = settings.value.githubToken.trim()
        if (token.isEmpty()) {
            _snackbar.tryEmit("اربط حساب GitHub أولاً")
            return
        }
        monitorJob?.cancel()
        _live.value = LiveBuildUiState(
            activeRecord = record,
            phaseLabelAr = statusLabel(record.status, record.conclusion),
            isPolling = record.status != "completed" && record.status != "error"
        )
        _openLiveTabEvent.tryEmit(Unit)
        if (record.status != "completed" && record.status != "error") {
            monitorJob = viewModelScope.launch { pollBuildRun(token, record) }
        }
    }

    fun rebuildExistingRepo(repo: GitHubRepoItem) {
        val token = settings.value.githubToken.trim()
        if (token.isEmpty()) return
        val owner = repo.fullName.substringBefore('/')
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            github.triggerWorkflowDispatch(token, owner, repo.name, "build-apk.yml", repo.defaultBranch)
                .onSuccess {
                    val rec = BuildRecord(
                        appName = repo.name,
                        packageName = "com.mood.${repo.name.replace(Regex("[^a-z0-9]"), "").ifBlank { "app" }}",
                        language = ProjectLanguage.ANDROID_NATIVE,
                        repoOwner = owner,
                        repoName = repo.name,
                        repoUrl = repo.htmlUrl,
                        branch = repo.defaultBranch,
                        isPrivate = repo.isPrivate,
                        status = "queued"
                    )
                    prefs.upsertBuildRecord(rec)
                    _openLiveTabEvent.tryEmit(Unit)
                    _snackbar.tryEmit("تم تشغيل إعادة البناء لـ ${repo.fullName}")
                    pollBuildRun(token, rec)
                }
                .onFailure { err ->
                    _snackbar.tryEmit("لم يُعثر على build-apk.yml في هذا المستودع أو تعذر التشغيل: ${err.message}")
                }
        }
    }

    fun retryActiveBuild() {
        val rec = _live.value.activeRecord ?: return
        val token = settings.value.githubToken.trim()
        if (token.isEmpty()) return
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            github.triggerWorkflowDispatch(token, rec.repoOwner, rec.repoName, "build-apk.yml", rec.branch)
                .onSuccess {
                    val updated = rec.copy(status = "queued", conclusion = "", errorSummaryAr = "")
                    prefs.upsertBuildRecord(updated)
                    _snackbar.tryEmit("تمت إعادة تشغيل البناء!")
                    pollBuildRun(token, updated)
                }
                .onFailure { err ->
                    _snackbar.tryEmit(err.message ?: "تعذر إعادة التشغيل")
                }
        }
    }

    fun refreshActiveRunNow() {
        val rec = _live.value.activeRecord ?: return
        val token = settings.value.githubToken.trim()
        if (token.isEmpty()) return
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch { pollBuildRun(token, rec, singleShot = true) }
    }

    fun fetchActiveJobLogs() {
        val rec = _live.value.activeRecord ?: return
        val jobId = _live.value.primaryJobId
        val token = settings.value.githubToken.trim()
        if (jobId == 0L || token.isEmpty()) {
            _snackbar.tryEmit("لا يوجد معرّف سجل متاح بعد — انتظر ثوانٍ")
            return
        }
        viewModelScope.launch {
            _live.value = _live.value.copy(isFetchingLog = true)
            github.downloadJobLog(token, rec.repoOwner, rec.repoName, jobId)
                .onSuccess { logText ->
                    val diag = if (rec.conclusion == "failure") BuildLogAnalyzer.analyzeFailure(logText) else rec.errorSummaryAr
                    val updated = rec.copy(errorSummaryAr = diag)
                    if (diag != rec.errorSummaryAr) prefs.upsertBuildRecord(updated)
                    _live.value = _live.value.copy(activeRecord = updated, rawLogTail = logText)
                }
                .onFailure { err ->
                    _snackbar.tryEmit(err.message ?: "تعذر تحميل السجل")
                }
            _live.value = _live.value.copy(isFetchingLog = false)
        }
    }

    private suspend fun pollBuildRun(
        token: String,
        initialRecord: BuildRecord,
        singleShot: Boolean = false
    ) {
        var record = initialRecord
        var attempts = 0
        var dispatchedFallback = false
        _live.value = _live.value.copy(activeRecord = record, isPolling = !singleShot)

        while (viewModelScope.isActive) {
            val runsRes = github.listWorkflowRuns(token, record.repoOwner, record.repoName)
            runsRes.onSuccess { runs ->
                val run = runs.firstOrNull { it.id == record.runId } ?: runs.firstOrNull()
                if (run == null) {
                    attempts++
                    _live.value = _live.value.copy(phaseLabelAr = "بانتظار بدء GitHub Actions (${attempts * 5}ث)...")
                    if (!dispatchedFallback && attempts >= 3) {
                        dispatchedFallback = true
                        github.triggerWorkflowDispatch(token, record.repoOwner, record.repoName, "build-apk.yml", record.branch)
                    }
                } else {
                    val stepsPair = github.fetchRunSteps(token, record.repoOwner, record.repoName, run.id).getOrNull()
                    val jobId = stepsPair?.first ?: 0L
                    val steps = stepsPair?.second.orEmpty()
                    record = record.copy(
                        runId = run.id,
                        runUrl = run.htmlUrl,
                        status = run.status,
                        conclusion = run.conclusion
                    )
                    prefs.upsertBuildRecord(record)
                    _live.value = _live.value.copy(
                        activeRecord = record,
                        phaseLabelAr = statusLabel(run.status, run.conclusion),
                        steps = steps,
                        primaryJobId = jobId
                    )

                    if (run.status == "completed") {
                        _live.value = _live.value.copy(isPolling = false)
                        if (run.conclusion == "success") {
                            downloadArtifactForRecord(token, record)
                        } else {
                            if (jobId != 0L) {
                                github.downloadJobLog(token, record.repoOwner, record.repoName, jobId).onSuccess { tail ->
                                    val diag = BuildLogAnalyzer.analyzeFailure(tail)
                                    record = record.copy(errorSummaryAr = diag)
                                    prefs.upsertBuildRecord(record)
                                    _live.value = _live.value.copy(activeRecord = record, rawLogTail = tail)
                                }
                            }
                            _snackbar.tryEmit("توقف البناء — راجع التشخيص العربي في شاشة المباشر")
                        }
                        return
                    }
                }
            }
            if (singleShot) {
                _live.value = _live.value.copy(isPolling = false)
                return
            }
            delay(5000)
        }
    }

    fun downloadArtifactForActive() {
        val rec = _live.value.activeRecord ?: return
        val token = settings.value.githubToken.trim()
        if (token.isEmpty() || rec.runId == 0L) return
        viewModelScope.launch { downloadArtifactForRecord(token, rec) }
    }

    private suspend fun downloadArtifactForRecord(token: String, record: BuildRecord) {
        _live.value = _live.value.copy(isDownloadingApk = true, phaseLabelAr = "جاري تنزيل ملف APK الجاهز...")
        val artifactsRes = github.listArtifacts(token, record.repoOwner, record.repoName, record.runId)
        val artifact = artifactsRes.getOrNull()?.firstOrNull()
        if (artifact == null) {
            _live.value = _live.value.copy(
                isDownloadingApk = false,
                phaseLabelAr = "اكتمل البناء ولكن لم يُعثر على ملف APK داخل Artifacts"
            )
            _snackbar.tryEmit("لم يُعثر على Artifact APK بعد")
            return
        }

        val apkDir = File(app.filesDir, "built_apks")
        github.downloadAndExtractApk(
            token = token,
            archiveDownloadUrl = artifact.archiveDownloadUrl,
            destDir = apkDir,
            desiredBaseName = record.repoName
        ).onSuccess { apkFile ->
            val updated = record.copy(
                apkLocalPath = apkFile.absolutePath,
                apkFileName = apkFile.name,
                apkSizeBytes = apkFile.length(),
                status = "completed",
                conclusion = "success"
            )
            prefs.upsertBuildRecord(updated)
            _live.value = _live.value.copy(
                activeRecord = updated,
                isDownloadingApk = false,
                phaseLabelAr = "ملف الـ APK جاهز للتثبيت أو المشاركة!"
            )
            _snackbar.tryEmit("تم تنزيل APK بنجاح (${formatMb(apkFile.length())})")
        }.onFailure { err ->
            _live.value = _live.value.copy(isDownloadingApk = false, phaseLabelAr = "تعذر تنزيل ملف APK")
            _snackbar.tryEmit(err.message ?: "فشل تحميل الـ APK")
        }
    }

    // ---- Save to Downloads / Share APK ----

    fun saveApkToDownloads(record: BuildRecord) {
        val file = File(record.apkLocalPath)
        if (!file.exists()) {
            _snackbar.tryEmit("ملف APK غير موجود محلياً — اضغط تنزيل أولاً")
            return
        }
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.Downloads.DISPLAY_NAME, record.apkFileName.ifBlank { "${record.repoName}.apk" })
                            put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MoodAPK")
                        }
                        val resolver = app.contentResolver
                        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                            ?: error("تعذر إنشاء ملف في التنزيلات")
                        resolver.openOutputStream(uri)?.use { out ->
                            file.inputStream().use { input -> input.copyTo(out) }
                        } ?: error("تعذر الكتابة إلى التنزيلات")
                        true
                    } else {
                        error("استخدم زر «مشاركة» أو افتح الملف على Android الأقدم")
                    }
                }
            }
            saved.onSuccess {
                _snackbar.tryEmit("تم حفظ الـ APK في مجلد التنزيلات: Downloads/MoodAPK")
            }.onFailure { err ->
                _snackbar.tryEmit(err.message ?: "تعذر الحفظ في التنزيلات")
            }
        }
    }

    fun buildShareApkIntent(record: BuildRecord): Intent? {
        val file = File(record.apkLocalPath)
        if (!file.exists()) {
            _snackbar.tryEmit("ملف APK غير موجود — اضغط إعادة التنزيل")
            return null
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrElse {
            _snackbar.tryEmit("تعذر مشاركة APK: ${it.message}")
            null
        }
    }

    fun deleteBuildRecord(record: BuildRecord) {
        viewModelScope.launch {
            if (record.apkLocalPath.isNotBlank()) {
                withContext(Dispatchers.IO) { runCatching { File(record.apkLocalPath).delete() } }
            }
            prefs.deleteBuildRecord(record.id)
            if (_live.value.activeRecord?.id == record.id) {
                _live.value = LiveBuildUiState()
            }
            _snackbar.tryEmit("تم حذف سجل «${record.appName}»")
        }
    }

    private fun statusLabel(status: String, conclusion: String): String = when {
        status == "uploading" -> "جاري رفع الملفات إلى GitHub..."
        status == "queued" -> "في قائمة انتظار GitHub Actions..."
        status == "in_progress" -> "جاري بناء ملف APK الآن..."
        status == "completed" && conclusion == "success" -> "اكتمل بناء الـ APK بنجاح!"
        status == "completed" && conclusion == "failure" -> "فشل البناء — راجع السبب والحل بالأسفل"
        status == "completed" && conclusion == "cancelled" -> "تم إلغاء عملية البناء"
        status == "error" -> "توقف بسبب خطأ"
        else -> "جاهز"
    }

    companion object {
        fun formatMb(bytes: Long): String {
            if (bytes <= 0L) return "0 KB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) String.format("%.1f MB", mb) else "${bytes / 1024} KB"
        }
    }
}
