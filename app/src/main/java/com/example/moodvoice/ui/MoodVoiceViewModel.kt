package com.example.moodvoice.ui

import android.app.Application
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MoodVoiceApp
import com.example.moodvoice.bot.BotRuntimeSnapshot
import com.example.moodvoice.bot.TelegramVoiceBotService
import com.example.moodvoice.data.NutqQuota
import com.example.moodvoice.data.StoredVoiceSettings
import com.example.moodvoice.model.ArabDialect
import com.example.moodvoice.model.ArabicVoiceCatalog
import com.example.moodvoice.model.CustomAudioClip
import com.example.moodvoice.model.CustomServerConfig
import com.example.moodvoice.model.CustomVoicePack
import com.example.moodvoice.model.SynthesizedAudio
import com.example.moodvoice.model.VoicePersona
import com.example.moodvoice.model.VoiceSample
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MoodVoiceViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MoodVoiceApp
    private val prefs = app.prefsStore
    private val telegram = app.telegramClient
    private val synthesizer = app.voiceSynthesizer

    val settings: StateFlow<StoredVoiceSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoredVoiceSettings())

    val runtime: StateFlow<BotRuntimeSnapshot> = app.runtimeBus.state

    private val _tokenInput = MutableStateFlow("")
    val tokenInput: StateFlow<String> = _tokenInput.asStateFlow()

    private val _elevenKeyInput = MutableStateFlow("")
    val elevenKeyInput: StateFlow<String> = _elevenKeyInput.asStateFlow()

    private val _isFetchingEleven = MutableStateFlow(false)
    val isFetchingEleven: StateFlow<Boolean> = _isFetchingEleven.asStateFlow()

    private val _isSyncingNutq = MutableStateFlow(false)
    val isSyncingNutq: StateFlow<Boolean> = _isSyncingNutq.asStateFlow()

    private val _isImportingPack = MutableStateFlow(false)
    val isImportingPack: StateFlow<Boolean> = _isImportingPack.asStateFlow()

    private val _cloningSampleId = MutableStateFlow<String?>(null)
    val cloningSampleId: StateFlow<String?> = _cloningSampleId.asStateFlow()

    private val _isVerifying = MutableStateFlow(false)
    val isVerifying: StateFlow<Boolean> = _isVerifying.asStateFlow()

    private val _selectedDialectFilter = MutableStateFlow<ArabDialect?>(null)
    val selectedDialectFilter: StateFlow<ArabDialect?> = _selectedDialectFilter.asStateFlow()

    private val _voiceSearchQuery = MutableStateFlow("")
    val voiceSearchQuery: StateFlow<String> = _voiceSearchQuery.asStateFlow()

    private val _previewingVoiceId = MutableStateFlow<String?>(null)
    val previewingVoiceId: StateFlow<String?> = _previewingVoiceId.asStateFlow()

    private val _playingClipId = MutableStateFlow<String?>(null)
    val playingClipId: StateFlow<String?> = _playingClipId.asStateFlow()

    private val _loadingVoiceId = MutableStateFlow<String?>(null)
    val loadingVoiceId: StateFlow<String?> = _loadingVoiceId.asStateFlow()

    private val _lastPreviewEngine = MutableStateFlow("")
    val lastPreviewEngine: StateFlow<String> = _lastPreviewEngine.asStateFlow()

    private val _nutqQuota = MutableStateFlow<NutqQuota?>(null)
    val nutqQuota: StateFlow<NutqQuota?> = _nutqQuota.asStateFlow()

    private val _speedPercent = MutableStateFlow(0)
    val speedPercent: StateFlow<Int> = _speedPercent.asStateFlow()

    private val _pitchHz = MutableStateFlow(0)
    val pitchHz: StateFlow<Int> = _pitchHz.asStateFlow()

    private val _studioText = MutableStateFlow("أهلاً بك يا صديقي، هذه تجربة صوتية حقيقية من تطبيق مغير الأصوات!")
    val studioText: StateFlow<String> = _studioText.asStateFlow()

    private val _isGeneratingStudio = MutableStateFlow(false)
    val isGeneratingStudio: StateFlow<Boolean> = _isGeneratingStudio.asStateFlow()

    private val _lastStudioFile = MutableStateFlow<File?>(null)
    val lastStudioFile: StateFlow<File?> = _lastStudioFile.asStateFlow()

    private val _lastStudioEngine = MutableStateFlow("")
    val lastStudioEngine: StateFlow<String> = _lastStudioEngine.asStateFlow()

    private val _isPlayingStudio = MutableStateFlow(false)
    val isPlayingStudio: StateFlow<Boolean> = _isPlayingStudio.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var saveTuningJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = prefs.settingsFlow.first()
            if (saved.botToken.isNotBlank() && _tokenInput.value.isBlank()) _tokenInput.value = saved.botToken
            if (saved.elevenLabsApiKey.isNotBlank() && _elevenKeyInput.value.isBlank()) _elevenKeyInput.value = saved.elevenLabsApiKey
            _speedPercent.value = saved.speedPercent
            _pitchHz.value = saved.pitchHz
            refreshQuota()
        }
    }

    fun refreshQuota() {
        viewModelScope.launch {
            _nutqQuota.value = synthesizer.fetchNutqQuota()
        }
    }

    fun syncNutqVoices() {
        if (_isSyncingNutq.value) return
        viewModelScope.launch {
            _isSyncingNutq.value = true
            synthesizer.fetchNutqVoices()
                .onSuccess { list ->
                    if (list.isNotEmpty()) {
                        prefs.saveSyncedNutqVoices(list)
                        app.runtimeBus.log("تم تحديث ${list.size} صوت عربي حقيقي من خادم Nutq")
                        _snackbar.tryEmit("تم تحديث ${list.size} صوت حقيقي من Nutq!")
                    } else {
                        _snackbar.tryEmit("لم يُرجع الخادم أصواتاً جديدة — ستبقى القائمة الأساسية فعّالة")
                    }
                }
                .onFailure { err ->
                    val msg = err.message ?: "تعذر تحديث القائمة"
                    app.runtimeBus.log("فشل مزامنة أصوات Nutq: $msg", isError = true)
                    _snackbar.tryEmit(msg)
                }
            refreshQuota()
            _isSyncingNutq.value = false
        }
    }

    fun onSpeedChange(value: Int) {
        _speedPercent.value = value.coerceIn(-35, 35)
        schedulePersistTuning()
    }

    fun onPitchChange(value: Int) {
        _pitchHz.value = value.coerceIn(-25, 25)
        schedulePersistTuning()
    }

    private fun schedulePersistTuning() {
        saveTuningJob?.cancel()
        saveTuningJob = viewModelScope.launch {
            delay(250)
            prefs.saveSpeedAndPitch(_speedPercent.value, _pitchHz.value)
        }
    }

    override fun onCleared() {
        saveTuningJob?.cancel()
        releasePlayer()
        super.onCleared()
    }

    fun onTokenChange(value: String) {
        _tokenInput.value = value.trim()
    }

    fun onElevenKeyChange(value: String) {
        _elevenKeyInput.value = value.trim()
    }

    fun connectElevenLabs() {
        val key = _elevenKeyInput.value.trim()
        if (key.isEmpty()) {
            _snackbar.tryEmit("أدخل مفتاح ElevenLabs API أولاً")
            return
        }
        viewModelScope.launch {
            _isFetchingEleven.value = true
            synthesizer.fetchElevenLabsVoices(key)
                .onSuccess { list ->
                    prefs.saveElevenLabs(key, list)
                    app.runtimeBus.log("تم جلب ${list.size} صوت حقيقي من حساب ElevenLabs!")
                    _snackbar.tryEmit("تم تحميل ${list.size} صوت حقيقي من ElevenLabs!")
                }
                .onFailure { err ->
                    app.runtimeBus.log("فشل الاتصال بـ ElevenLabs: ${err.message}", isError = true)
                    _snackbar.tryEmit("خطأ ElevenLabs: ${err.message}")
                }
            _isFetchingEleven.value = false
        }
    }

    fun disconnectElevenLabs() {
        viewModelScope.launch {
            prefs.clearElevenLabs()
            _elevenKeyInput.value = ""
            _snackbar.tryEmit("تم فصل حساب ElevenLabs")
        }
    }

    fun saveCustomServer(config: CustomServerConfig) {
        val cleaned = config.copy(
            baseUrl = config.baseUrl.trim(),
            apiKey = config.apiKey.trim(),
            modelName = config.modelName.trim().ifBlank { "tts-1" },
            voiceNamesCsv = config.voiceNamesCsv.trim()
        )
        if (cleaned.enabled && cleaned.baseUrl.isBlank()) {
            _snackbar.tryEmit("أدخل رابط الخادم الصوتي (Base URL) قبل التفعيل")
            return
        }
        viewModelScope.launch {
            prefs.saveCustomServer(cleaned)
            val count = cleaned.parsedVoices().size
            val msg = if (cleaned.enabled) {
                "تم حفظ وتفعيل الخادم المخصّص ($count صوت)"
            } else {
                "تم حفظ إعدادات الخادم المخصّص (معطّل حالياً)"
            }
            app.runtimeBus.log(msg)
            _snackbar.tryEmit(msg)
        }
    }

    // ---- Custom Voice Packs CRUD & SAF Import ----

    fun createCustomPack(name: String, description: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            _snackbar.tryEmit("اكتب اسم الحزمة الصوتية أولاً")
            return
        }
        viewModelScope.launch {
            val current = prefs.getSnapshot().customPacks
            val newPack = CustomVoicePack(
                name = cleanName,
                description = description.trim()
            )
            prefs.saveCustomPacks(listOf(newPack) + current)
            app.runtimeBus.log("تم إنشاء حزمة صوتية جديدة: $cleanName")
            _snackbar.tryEmit("تم إنشاء حزمة «$cleanName» — أضف مقاطعك الآن!")
        }
    }

    fun deleteCustomPack(packId: String) {
        viewModelScope.launch {
            val current = prefs.getSnapshot().customPacks
            val target = current.firstOrNull { it.id == packId } ?: return@launch
            if (target.clips.any { it.id == _playingClipId.value }) {
                releasePlayer()
            }
            withContext(Dispatchers.IO) {
                runCatching { File(app.filesDir, "custom_packs/$packId").deleteRecursively() }
            }
            prefs.saveCustomPacks(current.filterNot { it.id == packId })
            app.runtimeBus.log("تم حذف الحزمة الصوتية: ${target.name}")
            _snackbar.tryEmit("تم حذف حزمة «${target.name}»")
        }
    }

    fun importAudioClipsToPack(packId: String, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImportingPack.value = true
            val current = prefs.getSnapshot().customPacks
            val pack = current.firstOrNull { it.id == packId }
            if (pack == null) {
                _isImportingPack.value = false
                _snackbar.tryEmit("الحزمة غير موجودة")
                return@launch
            }

            val maxBytes = 25L * 1024L * 1024L
            var skippedTooLarge = 0
            val importedClips = withContext(Dispatchers.IO) {
                val packDir = File(app.filesDir, "custom_packs/$packId").apply { mkdirs() }
                val cr = app.contentResolver
                buildList {
                    uris.forEach { uri ->
                        runCatching {
                            val displayName = queryDisplayName(uri) ?: "مقطع_${System.currentTimeMillis()}"
                            val mime = cr.getType(uri)?.takeIf { it.isNotBlank() } ?: "audio/mpeg"
                            val extFromName = displayName.substringAfterLast('.', "").lowercase()
                            val ext = when {
                                extFromName in setOf("mp3", "ogg", "wav", "m4a", "opus", "aac", "flac") -> extFromName
                                else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase() ?: "mp3"
                            }
                            val title = displayName.substringBeforeLast('.').trim().ifBlank { "مقطع صوتي" }
                            val destFile = File(packDir, "${UUID.randomUUID()}.$ext")
                            cr.openInputStream(uri)?.use { input ->
                                destFile.outputStream().use { output ->
                                    val buffer = ByteArray(16 * 1024)
                                    var total = 0L
                                    while (true) {
                                        val read = input.read(buffer)
                                        if (read <= 0) break
                                        total += read
                                        if (total > maxBytes) {
                                            skippedTooLarge++
                                            error("too_large")
                                        }
                                        output.write(buffer, 0, read)
                                    }
                                }
                            } ?: error("unreadable")

                            if (destFile.exists() && destFile.length() > 64) {
                                add(
                                    CustomAudioClip(
                                        title = title,
                                        filePath = destFile.absolutePath,
                                        extension = ext,
                                        mimeType = mime
                                    )
                                )
                            } else {
                                destFile.delete()
                            }
                        }.onFailure {
                            // Handled gracefully below with summary toast
                        }
                    }
                }
            }

            if (importedClips.isNotEmpty()) {
                val updated = current.map { p ->
                    if (p.id == packId) p.copy(clips = p.clips + importedClips) else p
                }
                prefs.saveCustomPacks(updated)
                app.runtimeBus.log("تم استيراد ${importedClips.size} مقطع إلى حزمة «${pack.name}»")
                val extra = if (skippedTooLarge > 0) " (تخطي $skippedTooLarge ملف أكبر من 25MB)" else ""
                _snackbar.tryEmit("تمت إضافة ${importedClips.size} مقطع إلى «${pack.name}»$extra")
            } else {
                _snackbar.tryEmit(
                    if (skippedTooLarge > 0) "الملفات المختارة تتجاوز الحد الأقصى (25MB)"
                    else "تعذر قراءة الملفات الصوتية المختارة"
                )
            }
            _isImportingPack.value = false
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    fun renameClip(packId: String, clipId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) {
            _snackbar.tryEmit("لا يمكن ترك اسم المقطع فارغاً")
            return
        }
        viewModelScope.launch {
            val current = prefs.getSnapshot().customPacks
            val updated = current.map { p ->
                if (p.id == packId) {
                    p.copy(clips = p.clips.map { c -> if (c.id == clipId) c.copy(title = clean) else c })
                } else p
            }
            prefs.saveCustomPacks(updated)
            _snackbar.tryEmit("تم تعديل اسم المقطع إلى «$clean»")
        }
    }

    fun deleteClip(packId: String, clipId: String) {
        viewModelScope.launch {
            if (_playingClipId.value == clipId) releasePlayer()
            val current = prefs.getSnapshot().customPacks
            var removedFile: String? = null
            val updated = current.map { p ->
                if (p.id == packId) {
                    val target = p.clips.firstOrNull { it.id == clipId }
                    removedFile = target?.filePath
                    p.copy(clips = p.clips.filterNot { it.id == clipId })
                } else p
            }
            removedFile?.let { path ->
                withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
            }
            prefs.saveCustomPacks(updated)
            _snackbar.tryEmit("تم حذف المقطع من الحزمة")
        }
    }

    fun togglePlayCustomClip(clip: CustomAudioClip) {
        if (_playingClipId.value == clip.id) {
            releasePlayer()
            return
        }
        val file = File(clip.filePath)
        if (!file.exists()) {
            _snackbar.tryEmit("ملف المقطع غير موجود على الجهاز — أعد استيراده")
            return
        }
        playAudioFile(
            file = file,
            onStart = {
                _playingClipId.value = clip.id
                _previewingVoiceId.value = null
                _isPlayingStudio.value = false
            },
            onEnd = {
                _playingClipId.value = null
            }
        )
    }

    fun shareCustomClip(clip: CustomAudioClip): Intent? {
        val file = File(clip.filePath)
        if (!file.exists()) {
            _snackbar.tryEmit("ملف المقطع غير موجود على الجهاز")
            return null
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            Intent(Intent.ACTION_SEND).apply {
                type = clip.mimeType.ifBlank { "audio/*" }
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrElse {
            _snackbar.tryEmit("تعذر مشاركة المقطع: ${it.message}")
            null
        }
    }

    // ---- Instant Voice Sample Cloning (from Telegram or Device) ----

    fun importVoiceSample(uri: Uri, name: String) {
        viewModelScope.launch {
            _isImportingPack.value = true
            val maxBytes = 20L * 1024L * 1024L
            val savedSample = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = app.contentResolver
                    val displayName = queryDisplayName(uri) ?: "voice_sample.mp3"
                    val mime = cr.getType(uri)?.takeIf { it.isNotBlank() } ?: "audio/mpeg"
                    val extFromName = displayName.substringAfterLast('.', "").lowercase()
                    val ext = when {
                        extFromName in setOf("mp3", "ogg", "wav", "m4a", "opus", "aac", "flac") -> extFromName
                        else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase() ?: "mp3"
                    }
                    val finalName = name.trim()
                        .ifBlank { displayName.substringBeforeLast('.').trim() }
                        .ifBlank { "صوتي_المستنسخ" }
                        .take(40)
                    val sample = VoiceSample(
                        name = finalName,
                        filePath = "",
                        extension = ext,
                        mimeType = mime,
                        source = "device"
                    )
                    val dir = File(app.filesDir, "cloned_samples").apply { mkdirs() }
                    val destFile = File(dir, "${sample.id}.$ext")
                    cr.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var total = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) error("الملف أكبر من 20MB — اختر عيّنة أقصر")
                                output.write(buffer, 0, read)
                            }
                        }
                    } ?: error("تعذر قراءة الملف المختار")
                    if (!destFile.exists() || destFile.length() < 1024) {
                        destFile.delete()
                        error("ملف الصوت قصير جداً")
                    }
                    sample.copy(filePath = destFile.absolutePath)
                }
            }
            savedSample.onSuccess { s ->
                prefs.upsertVoiceSample(s)
                app.runtimeBus.log("تم حفظ عيّنة صوتية جديدة: «${s.name}»")
                _snackbar.tryEmit("تم حفظ العيّنة «${s.name}» — فعّل الإقرار واضغط استنساخ!")
            }.onFailure { err ->
                _snackbar.tryEmit(err.message ?: "تعذر استيراد العيّنة الصوتية")
            }
            _isImportingPack.value = false
        }
    }

    fun cloneVoiceSample(sampleId: String, target: String, consentGiven: Boolean) {
        if (!consentGiven) {
            _snackbar.tryEmit("يجب الموافقة على إقرار امتلاك الصوت أو إذن صاحبه أولاً")
            return
        }
        if (_cloningSampleId.value != null) return
        viewModelScope.launch {
            val s = prefs.getSnapshot()
            val sample = s.voiceSamples.firstOrNull { it.id == sampleId } ?: return@launch
            val file = File(sample.filePath)
            if (!file.exists()) {
                _snackbar.tryEmit("ملف العيّنة غير موجود على الجهاز — أعد إرساله أو استيراده")
                return@launch
            }
            _cloningSampleId.value = sampleId
            val isEleven = target == "elevenlabs"
            val result = if (isEleven) {
                synthesizer.cloneVoiceElevenLabs(
                    apiKey = s.elevenLabsApiKey,
                    name = sample.name,
                    audioFile = file,
                    mimeType = sample.mimeType
                )
            } else {
                synthesizer.cloneVoiceCustomServer(
                    cfg = s.customServer,
                    name = sample.name,
                    audioFile = file,
                    mimeType = sample.mimeType
                )
            }
            result.onSuccess { persona ->
                if (isEleven) {
                    prefs.upsertElevenVoice(persona)
                } else {
                    prefs.addCustomServerVoiceName(persona.engineVoiceId)
                }
                prefs.upsertVoiceSample(
                    sample.copy(
                        clonedVoiceId = persona.id,
                        clonedEngine = if (isEleven) "elevenlabs" else "custom_server"
                    )
                )
                prefs.setDefaultVoice(persona.id)
                app.runtimeBus.log("تم استنساخ وتفعيل «${persona.nameAr}» (${persona.engineVoiceId})")
                _snackbar.tryEmit("تم استنساخ «${persona.nameAr}» وتعيينه للاستوديو والبوت!")
            }.onFailure { err ->
                val msg = err.message ?: "تعذر استنساخ الصوت"
                app.runtimeBus.log("فشل استنساخ «${sample.name}»: $msg", isError = true)
                _snackbar.tryEmit(msg)
            }
            _cloningSampleId.value = null
        }
    }

    fun useClonedVoice(sample: VoiceSample) {
        if (sample.clonedVoiceId.isBlank()) return
        viewModelScope.launch {
            prefs.setDefaultVoice(sample.clonedVoiceId)
            _snackbar.tryEmit("تم تفعيل صوت «${sample.name}» للاستوديو!")
        }
    }

    fun deleteVoiceSample(sampleId: String) {
        viewModelScope.launch {
            if (_playingClipId.value == "sample:$sampleId") releasePlayer()
            val current = prefs.getSnapshot().voiceSamples
            val target = current.firstOrNull { it.id == sampleId } ?: return@launch
            withContext(Dispatchers.IO) { runCatching { File(target.filePath).delete() } }
            prefs.saveVoiceSamples(current.filterNot { it.id == sampleId })
            _snackbar.tryEmit("تم حذف العيّنة «${target.name}»")
        }
    }

    fun togglePlayVoiceSample(sample: VoiceSample) {
        val playKey = "sample:${sample.id}"
        if (_playingClipId.value == playKey) {
            releasePlayer()
            return
        }
        val file = File(sample.filePath)
        if (!file.exists()) {
            _snackbar.tryEmit("ملف العيّنة غير موجود على الجهاز")
            return
        }
        playAudioFile(
            file = file,
            onStart = {
                _playingClipId.value = playKey
                _previewingVoiceId.value = null
                _isPlayingStudio.value = false
            },
            onEnd = {
                _playingClipId.value = null
            }
        )
    }

    // ---- Telegram Bot Controls ----

    fun verifyToken() {
        val token = _tokenInput.value.trim()
        if (token.isEmpty()) {
            _snackbar.tryEmit("الرجاء إدخال توكن البوت من @BotFather أولاً")
            return
        }
        viewModelScope.launch {
            _isVerifying.value = true
            telegram.getMe(token)
                .onSuccess { info ->
                    prefs.saveBotToken(token, info.username)
                    app.runtimeBus.log("تم التحقق من البوت بنجاح: @${info.username}")
                    _snackbar.tryEmit("تم التحقق بنجاح: @${info.username}")
                }
                .onFailure { err ->
                    app.runtimeBus.log("فشل التحقق من التوكن: ${err.message}", isError = true)
                    _snackbar.tryEmit("خطأ في التوكن: ${err.message}")
                }
            _isVerifying.value = false
        }
    }

    fun startBot() {
        val token = _tokenInput.value.trim().ifBlank { settings.value.botToken.trim() }
        if (token.isEmpty()) {
            _snackbar.tryEmit("أدخل توكن البوت من @BotFather قبل التشغيل")
            return
        }
        viewModelScope.launch {
            prefs.saveBotToken(token)
            TelegramVoiceBotService.start(app, token)
            _snackbar.tryEmit("جاري تشغيل بوت تليجرام في الخلفية...")
        }
    }

    fun stopBot() {
        TelegramVoiceBotService.stop(app)
        _snackbar.tryEmit("تم إرسال أمر إيقاف البوت")
    }

    // ---- Voice Catalog & Preview ----

    fun setDialectFilter(dialect: ArabDialect?) {
        _selectedDialectFilter.value = dialect
    }

    fun onVoiceSearchChange(query: String) {
        _voiceSearchQuery.value = query
    }

    fun selectDefaultVoice(voice: VoicePersona) {
        viewModelScope.launch {
            prefs.setDefaultVoice(voice.id)
            _snackbar.tryEmit("تم اختيار الصوت: ${voice.nameAr} (${voice.engineVoiceId})")
        }
    }

    fun previewVoice(voice: VoicePersona) {
        if (_previewingVoiceId.value == voice.id) {
            releasePlayer()
            return
        }
        val currentSettings = settings.value
        viewModelScope.launch {
            releasePlayer()
            _loadingVoiceId.value = voice.id
            _lastPreviewEngine.value = ""
            synthesizer.synthesize(
                text = voice.sampleText,
                voice = voice,
                elevenLabsApiKey = currentSettings.elevenLabsApiKey,
                customServer = currentSettings.customServer,
                speedPercent = _speedPercent.value,
                pitchHz = _pitchHz.value
            )
                .onSuccess { audio ->
                    _lastPreviewEngine.value = audio.engineLabelAr
                    app.runtimeBus.log("معاينة حقيقية: ${audio.engineLabelAr}")
                    refreshQuota()
                    val file = writeTempAudio(audio, "preview_${voice.id.replace(Regex("[^a-zA-Z0-9_]"), "_")}")
                    playAudioFile(
                        file = file,
                        onStart = {
                            _previewingVoiceId.value = voice.id
                            _isPlayingStudio.value = false
                            _playingClipId.value = null
                        },
                        onEnd = {
                            _previewingVoiceId.value = null
                        }
                    )
                }
                .onFailure { err ->
                    val msg = err.message ?: "خطأ غير معروف"
                    app.runtimeBus.log("فشل معاينة ${voice.engineVoiceId}: $msg", isError = true)
                    _snackbar.tryEmit(msg)
                }
            _loadingVoiceId.value = null
        }
    }

    // ---- Studio ----

    fun onStudioTextChange(text: String) {
        _studioText.value = text
    }

    fun generateStudioVoice() {
        val text = _studioText.value.trim()
        if (text.isEmpty()) {
            _snackbar.tryEmit("اكتب نصاً عربياً أولاً لتحويله إلى صوت")
            return
        }
        val s = settings.value
        val voice = ArabicVoiceCatalog.findVoice(
            id = s.defaultVoiceId,
            elevenVoices = s.elevenVoices,
            customServerVoices = s.customServer.parsedVoices(),
            syncedNutqVoices = s.syncedNutqVoices
        )
        viewModelScope.launch {
            releasePlayer()
            _isGeneratingStudio.value = true
            synthesizer.synthesize(
                text = text,
                voice = voice,
                elevenLabsApiKey = s.elevenLabsApiKey,
                customServer = s.customServer,
                speedPercent = _speedPercent.value,
                pitchHz = _pitchHz.value
            )
                .onSuccess { audio ->
                    val file = writeTempAudio(audio, "mood_voice_${System.currentTimeMillis()}")
                    _lastStudioFile.value = file
                    _lastStudioEngine.value = audio.engineLabelAr
                    refreshQuota()
                    _snackbar.tryEmit("تم التوليد عبر: ${audio.engineLabelAr}")
                    playAudioFile(
                        file = file,
                        onStart = {
                            _isPlayingStudio.value = true
                            _previewingVoiceId.value = null
                            _playingClipId.value = null
                        },
                        onEnd = {
                            _isPlayingStudio.value = false
                        }
                    )
                }
                .onFailure { err ->
                    _snackbar.tryEmit(err.message ?: "تعذر توليد الصوت")
                }
            _isGeneratingStudio.value = false
        }
    }

    fun togglePlayLastStudio() {
        val file = _lastStudioFile.value ?: return
        if (!file.exists()) {
            _snackbar.tryEmit("الملف غير موجود — اضغط توليد من جديد")
            return
        }
        if (_isPlayingStudio.value) releasePlayer()
        else {
            playAudioFile(
                file = file,
                onStart = {
                    _isPlayingStudio.value = true
                    _previewingVoiceId.value = null
                    _playingClipId.value = null
                },
                onEnd = {
                    _isPlayingStudio.value = false
                }
            )
        }
    }

    fun shareLastStudioAudio(): Intent? {
        val file = _lastStudioFile.value ?: return null
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
        val mime = when (file.extension.lowercase()) {
            "ogg" -> "audio/ogg"
            "wav" -> "audio/wav"
            "m4a" -> "audio/mp4"
            else -> "audio/mpeg"
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun clearLogs() = app.runtimeBus.clearLogs()

    private fun writeTempAudio(audio: SynthesizedAudio, baseName: String): File {
        val dir = File(app.cacheDir, "voice_notes").apply { mkdirs() }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(15)?.forEach { it.delete() }
        return File(dir, "$baseName.${audio.extension}").apply { writeBytes(audio.bytes) }
    }

    private fun playAudioFile(file: File, onStart: () -> Unit, onEnd: () -> Unit) {
        releasePlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener {
                    onStart()
                    it.start()
                }
                setOnCompletionListener {
                    onEnd()
                    releasePlayer()
                }
                setOnErrorListener { _, _, _ ->
                    onEnd()
                    releasePlayer()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            onEnd()
            _snackbar.tryEmit("تعذر تشغيل الملف الصوتي")
        }
    }

    private fun releasePlayer() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        _previewingVoiceId.value = null
        _playingClipId.value = null
        _isPlayingStudio.value = false
    }
}
