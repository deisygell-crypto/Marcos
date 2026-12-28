package com.example.arabvoice.ui

import android.app.Application
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.arabvoice.data.AiRewriteState
import com.example.arabvoice.data.AppSettings
import com.example.arabvoice.data.ArabDialect
import com.example.arabvoice.data.AudioStorageAndShare
import com.example.arabvoice.data.DialectRewriterRepository
import com.example.arabvoice.data.GeminiTtsRepository
import com.example.arabvoice.data.GenerationStage
import com.example.arabvoice.data.PrefsStore
import com.example.arabvoice.data.SynthesizedAudio
import com.example.arabvoice.data.ToneStyle
import com.example.arabvoice.data.TtsEngineClient
import com.example.arabvoice.data.VoiceCatalog
import com.example.arabvoice.data.VoiceCategory
import com.example.arabvoice.data.VoiceClipRecord
import com.example.arabvoice.data.VoiceEngine
import com.example.arabvoice.data.VoiceSpeaker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val TAG = "StudioViewModel"
private const val MAX_INPUT_CHARS = 1500
const val MSA_SAMPLE_TEXT = "مرحباً بكم، أريد أن أخبركم اليوم عن فكرة رائعة ومفيدة جداً. هل أنتم مستعدون لسماع التفاصيل؟"

data class PlaybackState(
    val activeClipId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = PrefsStore(application)
    private val ttsClient = TtsEngineClient()
    private val geminiTts = GeminiTtsRepository()
    private val rewriter = DialectRewriterRepository()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _speakers = MutableStateFlow(VoiceCatalog.allDefaultSpeakers)
    val speakers: StateFlow<List<VoiceSpeaker>> = _speakers.asStateFlow()

    private val _textInput = MutableStateFlow(MSA_SAMPLE_TEXT)
    val textInput: StateFlow<String> = _textInput.asStateFlow()

    private val _lastOriginalText = MutableStateFlow<String?>(null)
    val lastOriginalText: StateFlow<String?> = _lastOriginalText.asStateFlow()

    private val _aiState = MutableStateFlow<AiRewriteState>(AiRewriteState.Idle)
    val aiState: StateFlow<AiRewriteState> = _aiState.asStateFlow()

    private val _generationStage = MutableStateFlow(GenerationStage.IDLE)
    val generationStage: StateFlow<GenerationStage> = _generationStage.asStateFlow()

    private val _generationError = MutableStateFlow<String?>(null)
    val generationError: StateFlow<String?> = _generationError.asStateFlow()

    private val _isSyncingVoices = MutableStateFlow(false)
    val isSyncingVoices: StateFlow<Boolean> = _isSyncingVoices.asStateFlow()

    private val _isPreviewingSpeakerId = MutableStateFlow<String?>(null)
    val isPreviewingSpeakerId: StateFlow<String?> = _isPreviewingSpeakerId.asStateFlow()

    private val _latestClip = MutableStateFlow<VoiceClipRecord?>(null)
    val latestClip: StateFlow<VoiceClipRecord?> = _latestClip.asStateFlow()

    private val _playback = MutableStateFlow(PlaybackState())
    val playback: StateFlow<PlaybackState> = _playback.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private val _requestSaveDocumentFallback = MutableSharedFlow<VoiceClipRecord>(extraBufferCapacity = 2)
    val requestSaveDocumentFallback: SharedFlow<VoiceClipRecord> = _requestSaveDocumentFallback.asSharedFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var aiJob: Job? = null
    private var generateJob: Job? = null
    private var pendingFallbackClip: VoiceClipRecord? = null
    private var initializedDefaults = false
    private var lastConvertedSignature: String? = null

    init {
        viewModelScope.launch {
            prefsStore.settingsFlow.collect { loaded ->
                _settings.value = loaded
                if (!initializedDefaults) {
                    initializedDefaults = true
                    _latestClip.value = withContext(Dispatchers.IO) {
                        loaded.clips.firstOrNull { File(it.filePath).exists() }
                    }
                    val migrated = prefsStore.needsStudioV2Migration()
                    val existingSpeaker = _speakers.value.firstOrNull { it.id == loaded.selectedSpeakerId }
                    if (existingSpeaker == null || (migrated && existingSpeaker.engine == VoiceEngine.NUTQ)) {
                        val defaultSp = VoiceCatalog.pickDefaultSpeaker(
                            _speakers.value,
                            loaded.selectedDialect,
                            loaded.selectedCategory,
                            preferStudioAi = true
                        )
                        persistSelection(
                            dialect = loaded.selectedDialect,
                            category = loaded.selectedCategory,
                            speaker = defaultSp,
                            tone = loaded.selectedTone
                        )
                    }
                    syncNutqVoices(silent = true)
                    if (loaded.elevenLabsApiKey.isNotBlank()) {
                        syncElevenLabsVoices(loaded.elevenLabsApiKey, silent = true)
                    }
                }
            }
        }
    }

    fun activeSpeaker(): VoiceSpeaker {
        val st = _settings.value
        val list = _speakers.value
        return list.firstOrNull { it.id == st.selectedSpeakerId }
            ?: VoiceCatalog.pickDefaultSpeaker(list, st.selectedDialect, st.selectedCategory, st.preferStudioAiVoice)
    }

    fun speakersForCurrentSelection(): List<VoiceSpeaker> {
        val st = _settings.value
        val list = _speakers.value
        val preferredEngine = if (st.preferStudioAiVoice) VoiceEngine.GEMINI_STUDIO else VoiceEngine.NUTQ
        val engineMatches = list.filter {
            it.engine == preferredEngine && it.dialect == st.selectedDialect && it.category == st.selectedCategory
        }
        val eleven = list.filter { it.engine == VoiceEngine.ELEVENLABS && it.category == st.selectedCategory }
        val custom = list.filter { it.engine == VoiceEngine.CUSTOM_SERVER && it.category == st.selectedCategory }
        return (engineMatches + eleven + custom).distinctBy { it.id }
            .ifEmpty { list.filter { it.dialect == st.selectedDialect && it.category == st.selectedCategory } }
    }

    fun setPreferStudioAiVoice(preferStudio: Boolean) {
        val st = _settings.value
        val nextSpeaker = VoiceCatalog.pickDefaultSpeaker(
            _speakers.value,
            st.selectedDialect,
            st.selectedCategory,
            preferStudioAi = preferStudio
        )
        _generationError.value = null
        viewModelScope.launch {
            prefsStore.setPreferStudioAiVoice(preferStudio)
            persistSelection(st.selectedDialect, st.selectedCategory, nextSpeaker, st.selectedTone)
        }
    }

    fun onTextChange(value: String) {
        if (value.length <= MAX_INPUT_CHARS) {
            _textInput.value = value
        } else {
            _textInput.value = value.take(MAX_INPUT_CHARS)
            emitSnackbar("الحد الأقصى للنص في المقطع الواحد $MAX_INPUT_CHARS حرف")
        }
        _generationError.value = null
        if (_aiState.value is AiRewriteState.Error) {
            _aiState.value = AiRewriteState.Idle
        }
    }

    fun fillMsaSample() {
        _textInput.value = MSA_SAMPLE_TEXT
        _lastOriginalText.value = null
        lastConvertedSignature = null
        _aiState.value = AiRewriteState.Idle
        _generationError.value = null
    }

    fun fillDialectSample() {
        _textInput.value = _settings.value.selectedDialect.sampleText
        _lastOriginalText.value = null
        lastConvertedSignature = null
        _aiState.value = AiRewriteState.Idle
        _generationError.value = null
    }

    fun clearText() {
        _textInput.value = ""
        _lastOriginalText.value = null
        lastConvertedSignature = null
        _aiState.value = AiRewriteState.Idle
        _generationError.value = null
    }

    fun revertToOriginalText() {
        val original = _lastOriginalText.value ?: return
        _textInput.value = original
        _lastOriginalText.value = null
        lastConvertedSignature = null
        _aiState.value = AiRewriteState.Idle
        emitSnackbar("تم الرجوع إلى النص الأصلي")
    }

    fun setAutoDialectRewrite(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoDialectRewrite(enabled)
        }
    }

    fun selectDialect(dialect: ArabDialect) {
        val st = _settings.value
        val nextSpeaker = VoiceCatalog.pickDefaultSpeaker(
            _speakers.value,
            dialect,
            st.selectedCategory,
            st.preferStudioAiVoice
        )
        if (_textInput.value.isBlank() || ArabDialect.entries.any { it.sampleText == _textInput.value }) {
            _textInput.value = dialect.sampleText
        }
        _generationError.value = null
        persistSelection(dialect, st.selectedCategory, nextSpeaker, st.selectedTone)
    }

    fun selectCategory(category: VoiceCategory) {
        val st = _settings.value
        val nextSpeaker = VoiceCatalog.pickDefaultSpeaker(
            _speakers.value,
            st.selectedDialect,
            category,
            st.preferStudioAiVoice
        )
        _generationError.value = null
        persistSelection(st.selectedDialect, category, nextSpeaker, st.selectedTone)
    }

    fun selectSpeaker(speaker: VoiceSpeaker) {
        val st = _settings.value
        val nextDialect = if (speaker.engine == VoiceEngine.ELEVENLABS) st.selectedDialect else speaker.dialect
        _generationError.value = null
        viewModelScope.launch {
            if (speaker.engine == VoiceEngine.GEMINI_STUDIO) {
                prefsStore.setPreferStudioAiVoice(true)
            } else if (speaker.engine == VoiceEngine.NUTQ) {
                prefsStore.setPreferStudioAiVoice(false)
            }
            persistSelection(nextDialect, speaker.category, speaker, st.selectedTone)
        }
    }

    fun selectTone(tone: ToneStyle) {
        val st = _settings.value
        val speaker = activeSpeaker()
        val speed = (speaker.recommendedSpeed + tone.speedDelta).coerceIn(0.80f, 1.25f)
        val pitch = (speaker.recommendedPitch + tone.pitchDelta).coerceIn(-20, 20)
        _generationError.value = null
        viewModelScope.launch {
            prefsStore.updateSelection(st.selectedDialect, st.selectedCategory, speaker.id, tone, speed, pitch)
        }
    }

    fun updateSpeed(speed: Float) {
        val st = _settings.value
        viewModelScope.launch {
            prefsStore.updateSelection(st.selectedDialect, st.selectedCategory, st.selectedSpeakerId, st.selectedTone, speed, st.pitch)
        }
    }

    fun updatePitch(pitch: Int) {
        val st = _settings.value
        viewModelScope.launch {
            prefsStore.updateSelection(st.selectedDialect, st.selectedCategory, st.selectedSpeakerId, st.selectedTone, st.speed, pitch)
        }
    }

    private fun persistSelection(
        dialect: ArabDialect,
        category: VoiceCategory,
        speaker: VoiceSpeaker,
        tone: ToneStyle
    ) {
        val speed = (speaker.recommendedSpeed + tone.speedDelta).coerceIn(0.80f, 1.25f)
        val pitch = (speaker.recommendedPitch + tone.pitchDelta).coerceIn(-20, 20)
        viewModelScope.launch {
            prefsStore.updateSelection(dialect, category, speaker.id, tone, speed, pitch)
        }
    }

    private fun signatureFor(text: String, settings: AppSettings): String {
        return "${text.trim()}|${settings.selectedDialect.id}|${settings.selectedCategory.id}|${settings.selectedTone.id}"
    }

    fun rewriteWithAi() {
        val raw = _textInput.value.trim()
        if (raw.isBlank()) {
            emitSnackbar("اكتب نصاً بالفصحى أو بأي لهجة أولاً")
            return
        }

        aiJob?.cancel()
        _generationError.value = null
        val st = _settings.value
        aiJob = viewModelScope.launch {
            _aiState.value = AiRewriteState.Loading
            try {
                val result = rewriter.rewriteToDialectStream(
                    inputText = raw,
                    dialect = st.selectedDialect,
                    category = st.selectedCategory,
                    tone = st.selectedTone,
                    onChunk = { accumulated ->
                        _aiState.value = AiRewriteState.Streaming(accumulated)
                    }
                )
                _aiState.value = AiRewriteState.Success(
                    originalText = raw,
                    text = result.text,
                    dialectName = st.selectedDialect.nameAr,
                    styleName = st.selectedTone.labelAr,
                    usedFallback = result.usedFallback
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI dialect rewrite timed out", e)
                _aiState.value = AiRewriteState.Error("انتهت مهلة صياغة الذكاء الاصطناعي. حاول مرة أخرى.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI dialect rewrite failed", e)
                val msg = e.localizedMessage.orEmpty()
                val friendly = formatAiError(
                    rawMessage = msg,
                    isSynthesis = false,
                    fallback = "تعذّرت الصياغة بالذكاء الاصطناعي. تحقق من الإنترنت وحاول مجدداً."
                )
                _aiState.value = AiRewriteState.Error(friendly)
            }
        }
    }

    fun applyAiRewrite() {
        val current = _aiState.value
        if (current is AiRewriteState.Success) {
            _lastOriginalText.value = current.originalText
            _textInput.value = current.text
            lastConvertedSignature = signatureFor(current.text, _settings.value)
            _aiState.value = AiRewriteState.Idle
            emitSnackbar("تم اعتماد النص بلهجة ${current.dialectName} وأسلوب ${current.styleName} ✓")
        }
    }

    fun dismissAiState() {
        aiJob?.cancel()
        _aiState.value = AiRewriteState.Idle
    }

    fun dismissGenerationError() {
        _generationError.value = null
    }

    private suspend fun synthesizeForSpeaker(
        text: String,
        speaker: VoiceSpeaker,
        st: AppSettings
    ): SynthesizedAudio {
        return when (speaker.engine) {
            VoiceEngine.GEMINI_STUDIO -> geminiTts.synthesizeStudioSpeech(
                text = text,
                speaker = speaker,
                dialect = st.selectedDialect,
                category = st.selectedCategory,
                tone = st.selectedTone
            )
            VoiceEngine.NUTQ, VoiceEngine.ELEVENLABS, VoiceEngine.CUSTOM_SERVER -> {
                val mp3Bytes = ttsClient.synthesizeMp3(
                    text = text,
                    speaker = speaker,
                    speed = st.speed,
                    pitch = st.pitch,
                    elevenLabsApiKey = st.elevenLabsApiKey,
                    customServerUrl = st.customServerUrl,
                    customServerKey = st.customServerKey
                )
                SynthesizedAudio(
                    bytes = mp3Bytes,
                    mimeType = "audio/mpeg",
                    fileExtension = "mp3",
                    engineUsed = speaker.engine.labelAr
                )
            }
        }
    }

    fun generateSpeech(skipAutoRewrite: Boolean = false) {
        val rawInput = _textInput.value.trim()
        if (rawInput.isBlank()) {
            emitSnackbar("اكتب النص أولاً قبل توليد الصوت")
            return
        }
        if (_generationStage.value != GenerationStage.IDLE) return

        val st = _settings.value
        val speaker = activeSpeaker()
        val needsRewrite = st.autoDialectRewrite &&
            !skipAutoRewrite &&
            lastConvertedSignature != signatureFor(rawInput, st)

        _generationError.value = null
        aiJob?.cancel()
        generateJob?.cancel()

        generateJob = viewModelScope.launch {
            var spokenText = rawInput
            var originalForRecord = _lastOriginalText.value.orEmpty()

            try {
                if (needsRewrite) {
                    _generationStage.value = GenerationStage.REWRITING_DIALECT
                    _aiState.value = AiRewriteState.Loading
                    val rewritten = try {
                        rewriter.rewriteToDialectStream(
                            inputText = rawInput,
                            dialect = st.selectedDialect,
                            category = st.selectedCategory,
                            tone = st.selectedTone,
                            onChunk = { accumulated ->
                                _aiState.value = AiRewriteState.Streaming(accumulated)
                            }
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Auto dialect rewrite failed before synthesis", e)
                        _aiState.value = AiRewriteState.Idle
                        val msg = e.localizedMessage.orEmpty()
                        _generationError.value = formatAiError(
                            rawMessage = msg,
                            isSynthesis = false,
                            fallback = "تعذّر ترتيب الكلام باللهجة تلقائياً. يمكنك إعادة المحاولة أو التوليد بالنص كما هو."
                        )
                        return@launch
                    }

                    spokenText = rewritten.text
                    originalForRecord = rawInput
                    _lastOriginalText.value = rawInput
                    _textInput.value = rewritten.text
                    lastConvertedSignature = signatureFor(rewritten.text, st)
                    _aiState.value = AiRewriteState.Idle
                }

                _generationStage.value = GenerationStage.SYNTHESIZING_MP3

                val audio = synthesizeForSpeaker(spokenText, speaker, st)

                val clipId = UUID.randomUUID().toString().take(8)
                val (file, durationMs) = AudioStorageAndShare.saveInternalAudio(
                    context = getApplication(),
                    clipId = clipId,
                    audioBytes = audio.bytes,
                    fileExtension = audio.fileExtension
                )

                val record = VoiceClipRecord(
                    id = clipId,
                    title = spokenText.replace('\n', ' ').take(40),
                    text = spokenText,
                    originalText = originalForRecord,
                    dialectId = st.selectedDialect.id,
                    categoryId = st.selectedCategory.id,
                    toneId = st.selectedTone.id,
                    speakerName = speaker.displayNameAr,
                    speakerBackendId = speaker.backendVoiceId,
                    engineLabel = speaker.engine.labelAr,
                    filePath = file.absolutePath,
                    mimeType = audio.mimeType,
                    sizeBytes = file.length(),
                    durationMs = durationMs
                )

                val updated = listOf(record) + st.clips
                prefsStore.saveClips(updated)
                _latestClip.value = record
                playClip(record)
                val formatLabel = audio.fileExtension.uppercase()
                emitSnackbar(
                    if (speaker.engine == VoiceEngine.GEMINI_STUDIO) {
                        "تم توليد صوت ستوديو بشري ($formatLabel) بلهجة ${st.selectedDialect.nameAr} ✓"
                    } else {
                        "تم توليد الصوت ($formatLabel) بنجاح ✓"
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Speech synthesis failed", e)
                val msg = e.localizedMessage.orEmpty()
                _generationError.value = if (speaker.engine == VoiceEngine.GEMINI_STUDIO) {
                    formatAiError(
                        rawMessage = msg,
                        isSynthesis = true,
                        fallback = "حدث خطأ أثناء توليد صوت ستوديو بشري."
                    )
                } else {
                    msg.ifBlank { "حدث خطأ أثناء توليد الصوت" }
                }
            } finally {
                _generationStage.value = GenerationStage.IDLE
            }
        }
    }

    fun loadClipIntoStudio(clip: VoiceClipRecord) {
        val dialect = ArabDialect.fromId(clip.dialectId)
        val category = VoiceCategory.fromId(clip.categoryId)
        val tone = ToneStyle.fromId(clip.toneId)
        val speaker = VoiceCatalog.pickDefaultSpeaker(
            _speakers.value,
            dialect,
            category,
            _settings.value.preferStudioAiVoice
        )
        _textInput.value = clip.originalText.ifBlank { clip.text }
        _lastOriginalText.value = null
        lastConvertedSignature = null
        _aiState.value = AiRewriteState.Idle
        _generationError.value = null
        persistSelection(dialect, category, speaker, tone)
        emitSnackbar("تم تحميل النص في الاستوديو — عدّل أو اختر لهجة أخرى")
    }

    fun previewSpeaker(speaker: VoiceSpeaker) {
        if (_isPreviewingSpeakerId.value != null) return
        _isPreviewingSpeakerId.value = speaker.id
        val st = _settings.value
        viewModelScope.launch {
            try {
                val sample = speaker.dialect.sampleText
                val audio = synthesizeForSpeaker(sample, speaker, st)
                val temp = File(
                    getApplication<Application>().cacheDir,
                    "voice_cache/preview_${speaker.id}.${audio.fileExtension}"
                )
                temp.parentFile?.mkdirs()
                temp.writeBytes(audio.bytes)
                playFile("preview_${speaker.id}", temp)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Preview failed", e)
                emitSnackbar(e.localizedMessage ?: "تعذّر تشغيل العيّنة")
            } finally {
                _isPreviewingSpeakerId.value = null
            }
        }
    }

    fun syncNutqVoices(silent: Boolean = false) {
        if (_isSyncingVoices.value) return
        _isSyncingVoices.value = true
        viewModelScope.launch {
            try {
                val fetched = ttsClient.fetchNutqVoices()
                val gemini = VoiceCatalog.geminiStudioSpeakers
                val currentEleven = _speakers.value.filter { it.engine == VoiceEngine.ELEVENLABS }
                val currentCustom = _speakers.value.filter { it.engine == VoiceEngine.CUSTOM_SERVER }
                _speakers.value = gemini + fetched + currentEleven + currentCustom
                if (!silent) {
                    emitSnackbar("تم تحديث أصوات نطق الحقيقية (${fetched.size} خيار)")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Nutq voice sync failed: ${e.message}")
                if (!silent) {
                    emitSnackbar(e.localizedMessage ?: "تعذّر تحديث قائمة الأصوات الآن")
                }
            } finally {
                _isSyncingVoices.value = false
            }
        }
    }

    fun saveAndSyncElevenLabs(apiKey: String) {
        val cleanKey = apiKey.trim()
        viewModelScope.launch {
            prefsStore.saveElevenLabsKey(cleanKey)
            if (cleanKey.isBlank()) {
                _speakers.value = _speakers.value.filter { it.engine != VoiceEngine.ELEVENLABS }
                emitSnackbar("تم مسح مفتاح ElevenLabs")
                return@launch
            }
            syncElevenLabsVoices(cleanKey, silent = false)
        }
    }

    private suspend fun syncElevenLabsVoices(apiKey: String, silent: Boolean) {
        _isSyncingVoices.value = true
        try {
            val elVoices = ttsClient.fetchElevenLabsVoices(apiKey, _settings.value.selectedDialect)
            val others = _speakers.value.filter { it.engine != VoiceEngine.ELEVENLABS }
            _speakers.value = others + elVoices
            if (!silent) {
                emitSnackbar("تم ربط ElevenLabs بنجاح (${elVoices.size} صوت حقيقي)")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ElevenLabs sync failed: ${e.message}")
            if (!silent) {
                emitSnackbar(e.localizedMessage ?: "تعذّر التحقق من مفتاح ElevenLabs")
            }
        } finally {
            _isSyncingVoices.value = false
        }
    }

    fun saveCustomServer(url: String, key: String) {
        val cleanUrl = url.trim().trimEnd('/')
        viewModelScope.launch {
            prefsStore.saveCustomServer(cleanUrl, key.trim())
            val others = _speakers.value.filter { it.engine != VoiceEngine.CUSTOM_SERVER }
            if (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                val customEntries = VoiceCategory.entries.map { cat ->
                    VoiceSpeaker(
                        id = "custom_${cat.id}",
                        backendVoiceId = cat.id,
                        displayNameAr = "صوت خادمك الخاص (${cat.shortAr})",
                        dialect = _settings.value.selectedDialect,
                        category = cat,
                        engine = VoiceEngine.CUSTOM_SERVER,
                        isNativeCategory = true,
                        noteAr = "متصل بخادمك الخاص: $cleanUrl"
                    )
                }
                _speakers.value = others + customEntries
                emitSnackbar("تم حفظ رابط الخادم الخاص وإضافة الأصوات")
            } else {
                _speakers.value = others
                if (cleanUrl.isNotBlank()) {
                    emitSnackbar("أدخل رابطاً يبدأ بـ https:// أو http://")
                }
            }
        }
    }

    fun onOutputFolderPicked(treeUri: Uri) {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        val label = AudioStorageAndShare.resolveFolderDisplayName(treeUri)
        viewModelScope.launch {
            prefsStore.saveOutputFolder(treeUri.toString(), label)
            emitSnackbar("تم اختيار مجلد الحفظ: $label")
        }
    }

    fun saveClipToChosenFolder(clip: VoiceClipRecord) {
        val source = File(clip.filePath)
        if (!source.exists()) {
            emitSnackbar("ملف الصوت لم يعد موجوداً")
            return
        }

        val folderUriRaw = _settings.value.outputFolderUri
        if (folderUriRaw.isBlank()) {
            pendingFallbackClip = clip
            _requestSaveDocumentFallback.tryEmit(clip)
            return
        }

        val ext = AudioStorageAndShare.extensionForMime(clip.mimeType, clip.filePath)
        val dialect = ArabDialect.fromId(clip.dialectId)
        val category = VoiceCategory.fromId(clip.categoryId)
        val fileName = AudioStorageAndShare.buildSuggestedFileName(dialect, category, ext)

        viewModelScope.launch {
            val result = AudioStorageAndShare.saveAudioToTreeFolder(
                context = getApplication(),
                treeUri = Uri.parse(folderUriRaw),
                sourceFile = source,
                desiredFileName = fileName,
                mimeType = clip.mimeType
            )
            result.onSuccess { savedUri ->
                val folderLabel = _settings.value.outputFolderLabel.ifBlank { "المجلد المختار" }
                val updated = _settings.value.clips.map { item ->
                    if (item.id == clip.id) item.copy(
                        savedFolderUri = savedUri.toString(),
                        savedFolderLabel = "$folderLabel/$fileName"
                    ) else item
                }
                prefsStore.saveClips(updated)
                if (_latestClip.value?.id == clip.id) {
                    _latestClip.value = updated.firstOrNull { it.id == clip.id }
                }
                emitSnackbar("تم حفظ ${ext.uppercase()} داخل مجلد: $folderLabel ✓")
            }.onFailure { err ->
                Log.e(TAG, "Folder save failed", err)
                pendingFallbackClip = clip
                _requestSaveDocumentFallback.tryEmit(clip)
            }
        }
    }

    fun onCreateDocumentPicked(destinationUri: Uri) {
        val clip = pendingFallbackClip ?: _latestClip.value ?: return
        pendingFallbackClip = null
        val source = File(clip.filePath)
        val ext = AudioStorageAndShare.extensionForMime(clip.mimeType, clip.filePath).uppercase()
        viewModelScope.launch {
            AudioStorageAndShare.saveAudioToDocumentUri(getApplication(), destinationUri, source)
                .onSuccess { emitSnackbar("تم حفظ ملف $ext بنجاح ✓") }
                .onFailure { emitSnackbar(it.localizedMessage ?: "تعذّر حفظ ملف الصوت") }
        }
    }

    fun sendToTelegram(clip: VoiceClipRecord) {
        val file = File(clip.filePath)
        if (!file.exists()) {
            emitSnackbar("ملف الصوت غير متوفر")
            return
        }
        val ok = AudioStorageAndShare.sendAudioToTelegram(getApplication(), file, clip.mimeType, "")
        if (!ok) {
            emitSnackbar("تعذّر فتح تليجرام أو قائمة المشاركة")
        }
    }

    fun deleteClip(clip: VoiceClipRecord) {
        if (_playback.value.activeClipId == clip.id) stopPlayback()
        runCatching { File(clip.filePath).delete() }
        val updated = _settings.value.clips.filterNot { it.id == clip.id }
        if (_latestClip.value?.id == clip.id) {
            _latestClip.value = updated.firstOrNull { File(it.filePath).exists() }
        }
        viewModelScope.launch {
            prefsStore.saveClips(updated)
            emitSnackbar("تم حذف المقطع")
        }
    }

    fun togglePlayClip(clip: VoiceClipRecord) {
        val st = _playback.value
        val mp = mediaPlayer
        if (st.activeClipId == clip.id && mp != null) {
            if (st.isPlaying) {
                runCatching { mp.pause() }
                _playback.value = st.copy(isPlaying = false)
            } else {
                runCatching { mp.start() }
                _playback.value = st.copy(isPlaying = true)
                startProgressPolling(clip.id)
            }
            return
        }
        playClip(clip)
    }

    fun playClip(clip: VoiceClipRecord) {
        val file = File(clip.filePath)
        if (!file.exists()) {
            emitSnackbar("الملف غير موجود على الجهاز")
            return
        }
        playFile(clip.id, file)
    }

    private fun playFile(clipId: String, file: File) {
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { player ->
                    player.start()
                    _playback.value = PlaybackState(
                        activeClipId = clipId,
                        isPlaying = true,
                        positionMs = 0,
                        durationMs = player.duration.coerceAtLeast(1)
                    )
                    startProgressPolling(clipId)
                }
                setOnCompletionListener {
                    _playback.value = PlaybackState(
                        activeClipId = clipId,
                        isPlaying = false,
                        positionMs = it.duration.coerceAtLeast(0),
                        durationMs = it.duration.coerceAtLeast(0)
                    )
                    progressJob?.cancel()
                }
                setOnErrorListener { _, _, _ ->
                    emitSnackbar("تعذّر تشغيل الملف الصوتي")
                    stopPlayback()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            Log.e(TAG, "Playback error", it)
            emitSnackbar("تعذّر تشغيل الصوت")
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        runCatching {
            mp.seekTo(positionMs)
            _playback.value = _playback.value.copy(positionMs = positionMs)
        }
    }

    fun stopPlayback() {
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
        _playback.value = PlaybackState()
    }

    private fun startProgressPolling(clipId: String) {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                val dur = runCatching { mp.duration }.getOrDefault(_playback.value.durationMs)
                _playback.value = PlaybackState(
                    activeClipId = clipId,
                    isPlaying = playing,
                    positionMs = pos,
                    durationMs = dur.coerceAtLeast(1)
                )
                if (!playing) break
                delay(150L)
            }
        }
    }

    private fun formatAiError(
        rawMessage: String,
        isSynthesis: Boolean,
        fallback: String
    ): String {
        val lower = rawMessage.lowercase()
        return when {
            "app check" in lower -> {
                if (isSynthesis) {
                    "تعذّر التحقق من أمان الجهاز (Firebase App Check). تأكد من تحديث التطبيق لأحدث نسخة ومن وجود خدمات Google Play واتصال الإنترنت بدون VPN، أو بدّل إلى «MP3 مباشر» مؤقتاً. ($rawMessage)"
                } else {
                    "تعذّر التحقق من أمان الجهاز (Firebase App Check). تأكد من تثبيت أحدث نسخة من التطبيق وإيقاف VPN مؤقتاً ثم أعد المحاولة، أو اضغط «توليد بالنص كما هو». ($rawMessage)"
                }
            }
            "firebaseapp" in lower || "not initialized" in lower -> {
                if (isSynthesis) {
                    "محرك ستوديو بشري (Gemini AI) يحتاج ملف google-services.json في نسخة GitHub. بدّل إلى «MP3 مباشر (نطق)» بالأعلى للعمل فوراً."
                } else {
                    "ميزة إعادة الصياغة الذكية تحتاج ربط ملف google-services.json في إعدادات GitHub. يمكنك توليد الصوت مباشرة بالنص كما هو."
                }
            }
            rawMessage.isNotBlank() -> rawMessage
            else -> fallback
        }
    }

    private fun emitSnackbar(message: String) {
        _snackbar.tryEmit(message)
    }

    override fun onCleared() {
        stopPlayback()
        aiJob?.cancel()
        generateJob?.cancel()
        super.onCleared()
    }
}
