package com.example.lockphone.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.lockphone.crypto.AesVaultEngine
import com.example.lockphone.data.OperationProgress
import com.example.lockphone.data.FolderCryptoManager
import com.example.lockphone.data.ProtectedFolder
import com.example.lockphone.data.VaultFormatters
import com.example.lockphone.data.VaultLogEntry
import com.example.lockphone.data.VaultPrefsStore
import com.example.lockphone.data.VaultSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val MAX_FAILED_ATTEMPTS = 5
private const val LOCKOUT_DURATION_MS = 30_000L

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = VaultPrefsStore(application)

    private val _settings = MutableStateFlow(VaultSettings())
    val settings: StateFlow<VaultSettings> = _settings.asStateFlow()

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthBusy = MutableStateFlow(false)
    val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _folderStats = MutableStateFlow<List<ProtectedFolder>>(emptyList())
    val folderStats: StateFlow<List<ProtectedFolder>> = _folderStats.asStateFlow()

    private val _progress = MutableStateFlow(OperationProgress())
    val progress: StateFlow<OperationProgress> = _progress.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    // Held strictly in RAM while unlocked; wiped with zeros on lock or ViewModel clear.
    private var unlockedKeyBytes: ByteArray? = null
    private var activeOpJob: Job? = null
    private var statsScannedOnUnlock = false
    var isLaunchingSystemPicker: Boolean = false

    init {
        viewModelScope.launch {
            prefsStore.settingsFlow.collect { loaded ->
                _settings.value = loaded
                _isSettingsLoaded.value = true
                // Keep folder stats synced with persisted folder list
                val existingByUri = _folderStats.value.associateBy { it.uriString }
                _folderStats.value = loaded.folders.map { f ->
                    existingByUri[f.uriString]?.copy(displayName = f.displayName) ?: f
                }
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun setupMasterPassword(password: String, confirmPassword: String) {
        if (password.length < 4) {
            _authError.value = "اختر كلمة سر من 4 أحرف أو أرقام على الأقل"
            return
        }
        if (password != confirmPassword) {
            _authError.value = "كلمتا السر غير متطابقتين"
            return
        }
        if (_isAuthBusy.value) return

        _isAuthBusy.value = true
        _authError.value = null
        val chars = password.toCharArray()
        viewModelScope.launch {
            try {
                val (salt, key, verifier) = withContext(Dispatchers.Default) {
                    val s = AesVaultEngine.generateSalt()
                    val k = AesVaultEngine.deriveAesKey(chars, s, AesVaultEngine.DEFAULT_PBKDF2_ITERATIONS)
                    val v = AesVaultEngine.createKeyVerifier(k)
                    Triple(s, k, v)
                }
                prefsStore.savePasswordCredential(salt, verifier, AesVaultEngine.DEFAULT_PBKDF2_ITERATIONS)
                replaceActiveKey(key)
                _isUnlocked.value = true
                refreshAllStats()
                emitSnackbar("تم تثبيت كلمة السر وتفعيل التشفير AES-256 ✓")
            } finally {
                chars.fill('\u0000')
                _isAuthBusy.value = false
            }
        }
    }

    fun unlockWithPassword(password: String) {
        val st = _settings.value
        val now = System.currentTimeMillis()
        if (now < st.lockoutUntilMs) {
            val secs = ((st.lockoutUntilMs - now) / 1000L).coerceAtLeast(1L)
            _authError.value = "تم الإغلاق المؤقت لحمايتك. انتظر $secs ثانية"
            return
        }
        if (password.isBlank()) {
            _authError.value = "أدخل كلمة السر لفتح التطبيق"
            return
        }
        if (_isAuthBusy.value) return

        _isAuthBusy.value = true
        _authError.value = null
        val chars = password.toCharArray()
        viewModelScope.launch {
            try {
                val salt = Base64.decode(st.saltBase64, Base64.NO_WRAP)
                val verifier = Base64.decode(st.verifierBase64, Base64.NO_WRAP)
                val (isValid, derivedKey) = withContext(Dispatchers.Default) {
                    val k = AesVaultEngine.deriveAesKey(chars, salt, st.iterations)
                    val ok = AesVaultEngine.verifyKey(k, verifier)
                    if (!ok) k.fill(0)
                    ok to k
                }
                if (isValid) {
                    prefsStore.resetFailedAttempts()
                    replaceActiveKey(derivedKey)
                    _isUnlocked.value = true
                    if (!statsScannedOnUnlock) {
                        statsScannedOnUnlock = true
                        refreshAllStats()
                    }
                } else {
                    val nextAttempts = st.failedAttempts + 1
                    val lockoutUntil = if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
                        System.currentTimeMillis() + LOCKOUT_DURATION_MS
                    } else 0L
                    prefsStore.recordFailedAttempt(if (lockoutUntil > 0L) 0 else nextAttempts, lockoutUntil)
                    _authError.value = if (lockoutUntil > 0L) {
                        "محاولات خاطئة متكررة! تم القفل مؤقتاً لمدة 30 ثانية"
                    } else {
                        "كلمة السر غير صحيحة (${nextAttempts}/$MAX_FAILED_ATTEMPTS)"
                    }
                }
            } finally {
                chars.fill('\u0000')
                _isAuthBusy.value = false
            }
        }
    }

    fun lockNow() {
        activeOpJob?.cancel()
        activeOpJob = null
        _progress.value = OperationProgress()
        wipeActiveKey()
        _isUnlocked.value = false
        statsScannedOnUnlock = false
        _authError.value = null
    }

    fun onAppBackgrounded() {
        if (isLaunchingSystemPicker) {
            isLaunchingSystemPicker = false
            return
        }
        if (_settings.value.autoLockOnBackground && _isUnlocked.value && !_progress.value.isRunning) {
            lockNow()
        }
    }

    fun addProtectedFolder(treeUri: Uri) {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        val uriString = treeUri.toString()
        val current = _settings.value.folders
        if (current.any { it.uriString == uriString }) {
            emitSnackbar("هذا المجلد مضاف بالفعل")
            return
        }
        val newFolder = ProtectedFolder(
            uriString = uriString,
            displayName = FolderCryptoManager.resolveFolderDisplayName(treeUri)
        )
        viewModelScope.launch {
            prefsStore.saveFolders(current + newFolder)
            val scanned = FolderCryptoManager.scanFolder(ctx, newFolder)
            _folderStats.value = (_folderStats.value.filterNot { it.uriString == uriString }) + scanned
            emitSnackbar("تمت إضافة مجلد «${newFolder.displayName}» (${scanned.totalFiles} ملف)")
        }
    }

    fun removeFolder(folder: ProtectedFolder) {
        val updated = _settings.value.folders.filterNot { it.uriString == folder.uriString }
        viewModelScope.launch {
            prefsStore.saveFolders(updated)
            emitSnackbar("تمت إزالة المجلد من القائمة (لم تُحذف ملفاته)")
        }
    }

    fun refreshAllStats() {
        if (_isScanning.value) return
        val folders = _settings.value.folders
        if (folders.isEmpty()) {
            _folderStats.value = emptyList()
            return
        }
        _isScanning.value = true
        viewModelScope.launch {
            try {
                val scanned = folders.map { FolderCryptoManager.scanFolder(getApplication(), it) }
                _folderStats.value = scanned
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun encryptAllFolders() {
        val folders = _folderStats.value.ifEmpty { _settings.value.folders }
        runBatchOperation(folders = folders, isEncrypting = true, labelAr = "تشفير الكل")
    }

    fun decryptAllFolders() {
        val folders = _folderStats.value.ifEmpty { _settings.value.folders }
        runBatchOperation(folders = folders, isEncrypting = false, labelAr = "فك تشفير الكل")
    }

    fun encryptSingleFolder(folder: ProtectedFolder) {
        runBatchOperation(folders = listOf(folder), isEncrypting = true, labelAr = "تشفير ${folder.displayName}")
    }

    fun decryptSingleFolder(folder: ProtectedFolder) {
        runBatchOperation(folders = listOf(folder), isEncrypting = false, labelAr = "فك تشفير ${folder.displayName}")
    }

    fun cancelActiveOperation() {
        activeOpJob?.cancel()
    }

    private fun runBatchOperation(
        folders: List<ProtectedFolder>,
        isEncrypting: Boolean,
        labelAr: String
    ) {
        val key = unlockedKeyBytes
        if (key == null) {
            emitSnackbar("أدخل كلمة السر أولاً")
            return
        }
        if (folders.isEmpty()) {
            emitSnackbar("أضف مجلداً واحداً على الأقل أولاً")
            return
        }
        if (_progress.value.isRunning) return

        activeOpJob?.cancel()
        activeOpJob = viewModelScope.launch {
            try {
                val result = if (isEncrypting) {
                    FolderCryptoManager.encryptFolders(
                        context = getApplication(),
                        folders = folders,
                        keyBytes = key,
                        hideFileNames = _settings.value.hideFileNames,
                        onProgress = { _progress.value = it }
                    )
                } else {
                    FolderCryptoManager.decryptFolders(
                        context = getApplication(),
                        folders = folders,
                        keyBytes = key,
                        onProgress = { _progress.value = it }
                    )
                }

                val log = VaultLogEntry(
                    id = UUID.randomUUID().toString().take(8),
                    timestampMs = System.currentTimeMillis(),
                    isEncryptAction = isEncrypting,
                    titleAr = labelAr,
                    successCount = result.successCount,
                    skippedCount = result.skippedCount,
                    failedCount = result.failedCount,
                    processedBytes = result.processedBytes,
                    durationMs = result.durationMs,
                    noteAr = result.firstErrorAr.orEmpty()
                )
                prefsStore.saveLogs(listOf(log) + _settings.value.logs)
                refreshAllStats()

                val durationLabel = VaultFormatters.formatDuration(result.durationMs)
                val summary = when {
                    result.successCount == 0 && result.failedCount == 0 -> {
                        if (isEncrypting) "جميع الملفات مشفّرة بالفعل ✓" else "جميع الملفات مفكوكة التشفير بالفعل ✓"
                    }
                    result.failedCount > 0 -> {
                        "${if (isEncrypting) "تم تشفير" else "تم فك تشفير"} ${result.successCount} ملف • فشل ${result.failedCount} (${result.firstErrorAr.orEmpty()})"
                    }
                    else -> {
                        "${if (isEncrypting) "تم تشفير" else "تم فك تشفير"} ${result.successCount} ملف خلال $durationLabel ✓"
                    }
                }
                emitSnackbar(summary)
            } catch (_: CancellationException) {
                emitSnackbar("تم إيقاف العملية بأمان (لم يُحذف أي ملف غير مكتمل)")
                refreshAllStats()
            } finally {
                _progress.value = OperationProgress()
            }
        }
    }

    fun toggleAutoLock(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setAutoLock(enabled) }
    }

    fun toggleHideFileNames(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setHideFileNames(enabled) }
    }

    fun changeMasterPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit
    ) {
        val totalEncrypted = _folderStats.value.sumOf { it.encryptedCount }
        if (totalEncrypted > 0) {
            emitSnackbar("فك تشفير جميع الملفات ($totalEncrypted) أولاً قبل تغيير كلمة السر حتى لا تفقدها")
            return
        }
        if (newPassword.length < 4) {
            emitSnackbar("كلمة السر الجديدة يجب أن تكون 4 أحرف أو أرقام على الأقل")
            return
        }
        if (newPassword != confirmPassword) {
            emitSnackbar("كلمتا السر الجديدتان غير متطابقتين")
            return
        }

        val st = _settings.value
        val curChars = currentPassword.toCharArray()
        val newChars = newPassword.toCharArray()
        viewModelScope.launch {
            try {
                val salt = Base64.decode(st.saltBase64, Base64.NO_WRAP)
                val verifier = Base64.decode(st.verifierBase64, Base64.NO_WRAP)
                val result = withContext(Dispatchers.Default) {
                    val curKey = AesVaultEngine.deriveAesKey(curChars, salt, st.iterations)
                    val ok = AesVaultEngine.verifyKey(curKey, verifier)
                    curKey.fill(0)
                    if (!ok) {
                        null
                    } else {
                        val newSalt = AesVaultEngine.generateSalt()
                        val newKey = AesVaultEngine.deriveAesKey(newChars, newSalt, AesVaultEngine.DEFAULT_PBKDF2_ITERATIONS)
                        val newVerifier = AesVaultEngine.createKeyVerifier(newKey)
                        Triple(newSalt, newKey, newVerifier)
                    }
                }
                if (result == null) {
                    emitSnackbar("كلمة السر الحالية غير صحيحة")
                } else {
                    prefsStore.savePasswordCredential(result.first, result.third, AesVaultEngine.DEFAULT_PBKDF2_ITERATIONS)
                    replaceActiveKey(result.second)
                    emitSnackbar("تم تغيير كلمة السر بنجاح ✓")
                    onSuccess()
                }
            } finally {
                curChars.fill('\u0000')
                newChars.fill('\u0000')
            }
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            prefsStore.saveLogs(emptyList())
            emitSnackbar("تم مسح سجل العمليات")
        }
    }

    private fun replaceActiveKey(newKey: ByteArray) {
        unlockedKeyBytes?.fill(0)
        unlockedKeyBytes = newKey
    }

    private fun wipeActiveKey() {
        unlockedKeyBytes?.fill(0)
        unlockedKeyBytes = null
    }

    private fun emitSnackbar(msg: String) {
        _snackbar.tryEmit(msg)
    }

    override fun onCleared() {
        activeOpJob?.cancel()
        wipeActiveKey()
        super.onCleared()
    }
}
