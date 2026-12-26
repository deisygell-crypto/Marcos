package com.example.cameramood.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CameraMoodApp
import com.example.cameramood.data.CameraSettings
import com.example.cameramood.engine.BeautyParams
import com.example.cameramood.engine.BeautyRetouchEngine
import com.example.cameramood.engine.BokehEngineStatus
import com.example.cameramood.engine.CameraMoodEngine
import com.example.cameramood.engine.ColorScienceEngine
import com.example.cameramood.engine.StabilizationMonitor
import com.example.cameramood.engine.StabilityTelemetry
import com.example.cameramood.model.AspectRatioOption
import com.example.cameramood.model.BokehStyle
import com.example.cameramood.model.CameraMode
import com.example.cameramood.model.CapturedPhoto
import com.example.cameramood.model.EditParams
import com.example.cameramood.model.ExifMetadata
import com.example.cameramood.model.FlashModeOption
import com.example.cameramood.model.FocalPreset
import com.example.cameramood.model.GridMode
import com.example.cameramood.model.HardwareCapabilities
import com.example.cameramood.model.MoodProfile
import com.example.cameramood.model.ProControlsState
import com.example.cameramood.model.VIVO_IPHONE_FOCAL_PRESETS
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EditorUiState(
    val sourcePhoto: CapturedPhoto? = null,
    val baseBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val params: EditParams = EditParams(),
    val isProcessing: Boolean = false,
    val isSaving: Boolean = false,
    val showBefore: Boolean = false,
    val histogram: Triple<FloatArray, FloatArray, FloatArray>? = null
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as CameraMoodApp
    val prefsStore = app.prefsStore
    private val storage = app.photoStorage
    private val bokehEngine = app.bokehEngine
    val engine = CameraMoodEngine(application)
    private val stabilizationMonitor = StabilizationMonitor(application)
    val stabilityTelemetry: StateFlow<StabilityTelemetry> = stabilizationMonitor.telemetry

    val settings: StateFlow<CameraSettings> = prefsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CameraSettings())

    private val _mode = MutableStateFlow(CameraMode.PHOTO)
    val mode: StateFlow<CameraMode> = _mode.asStateFlow()

    private val _mood = MutableStateFlow(MoodProfile.IPHONE_NATURAL)
    val mood: StateFlow<MoodProfile> = _mood.asStateFlow()

    private val _flashMode = MutableStateFlow(FlashModeOption.OFF)
    val flashMode: StateFlow<FlashModeOption> = _flashMode.asStateFlow()

    private val _aspectRatio = MutableStateFlow(AspectRatioOption.RATIO_4_3)
    val aspectRatio: StateFlow<AspectRatioOption> = _aspectRatio.asStateFlow()

    private val _timerSeconds = MutableStateFlow(0)
    val timerSeconds: StateFlow<Int> = _timerSeconds.asStateFlow()

    private val _countdownRemaining = MutableStateFlow(0)
    val countdownRemaining: StateFlow<Int> = _countdownRemaining.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(false)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val _selectedFocal = MutableStateFlow(VIVO_IPHONE_FOCAL_PRESETS[1]) // 24mm
    val selectedFocal: StateFlow<FocalPreset> = _selectedFocal.asStateFlow()

    private val _currentZoom = MutableStateFlow(1f)
    val currentZoom: StateFlow<Float> = _currentZoom.asStateFlow()

    private val _apertureF = MutableStateFlow(2.0f)
    val apertureF: StateFlow<Float> = _apertureF.asStateFlow()

    private val _bokehStyle = MutableStateFlow(BokehStyle.CREAMY)
    val bokehStyle: StateFlow<BokehStyle> = _bokehStyle.asStateFlow()

    private val _studioLight = MutableStateFlow(false)
    val studioLight: StateFlow<Boolean> = _studioLight.asStateFlow()

    private val _focusBackground = MutableStateFlow(false)
    val focusBackground: StateFlow<Boolean> = _focusBackground.asStateFlow()

    private val _autoColorEnabled = MutableStateFlow(true)
    val autoColorEnabled: StateFlow<Boolean> = _autoColorEnabled.asStateFlow()

    private val _stabilizationEnabled = MutableStateFlow(true)
    val stabilizationEnabled: StateFlow<Boolean> = _stabilizationEnabled.asStateFlow()

    private val _bokehStatus = MutableStateFlow(BokehEngineStatus.SUBJECT_READY)
    val bokehStatus: StateFlow<BokehEngineStatus> = _bokehStatus.asStateFlow()

    private val _beauty = MutableStateFlow(BeautyParams())
    val beauty: StateFlow<BeautyParams> = _beauty.asStateFlow()

    private val _livePreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val livePreviewBitmap: StateFlow<Bitmap?> = _livePreviewBitmap.asStateFlow()

    private val _pro = MutableStateFlow(ProControlsState())
    val pro: StateFlow<ProControlsState> = _pro.asStateFlow()

    private val _capabilities = MutableStateFlow(HardwareCapabilities())
    val capabilities: StateFlow<HardwareCapabilities> = _capabilities.asStateFlow()

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _captureFlashTrigger = MutableStateFlow(0L)
    val captureFlashTrigger: StateFlow<Long> = _captureFlashTrigger.asStateFlow()

    private val _recentPhotos = MutableStateFlow<List<CapturedPhoto>>(emptyList())
    val recentPhotos: StateFlow<List<CapturedPhoto>> = _recentPhotos.asStateFlow()

    private val _editor = MutableStateFlow(EditorUiState())
    val editor: StateFlow<EditorUiState> = _editor.asStateFlow()

    private val _showGallery = MutableStateFlow(false)
    val showGallery: StateFlow<Boolean> = _showGallery.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    private var previewRenderJob: Job? = null

    init {
        refreshGallery()
        stabilizationMonitor.start()
        engine.liveFrameListener = { frame -> processLiveFrame(frame) }
        syncLivePipelineFlag()
        viewModelScope.launch {
            settings.collect { s ->
                engine.setLiveMirror(s.mirrorFrontCamera)
            }
        }
    }

    override fun onCleared() {
        stabilizationMonitor.stop()
        super.onCleared()
    }

    val isLiveEffectActive: Boolean
        get() = _mode.value == CameraMode.PORTRAIT ||
            _beauty.value.isActive ||
            _mood.value != MoodProfile.IPHONE_NATURAL ||
            _studioLight.value ||
            _autoColorEnabled.value

    private fun syncLivePipelineFlag() {
        val active = isLiveEffectActive
        engine.livePipelineEnabled = active
        if (!active) {
            _livePreviewBitmap.value = null
            bokehEngine.resetLiveTemporalState()
        }
    }

    private fun processLiveFrame(frame: Bitmap) {
        if (!isLiveEffectActive) {
            frame.recycle()
            return
        }
        try {
            val curMode = _mode.value
            val curMood = _mood.value
            val curBeauty = _beauty.value
            val curAperture = _apertureF.value
            val curStyle = _bokehStyle.value
            val curStudio = _studioLight.value
            val curInvert = _focusBackground.value
            val curAuto = _autoColorEnabled.value

            val afterBeauty = if (curBeauty.isActive) {
                BeautyRetouchEngine.applyBeauty(frame, curBeauty, isPreview = true)
            } else frame
            if (afterBeauty !== frame) frame.recycle()

            val afterBokeh = if (curMode == CameraMode.PORTRAIT || curStudio) {
                val res = runBlocking {
                    bokehEngine.applyPortraitBokehWithStatus(
                        src = afterBeauty,
                        apertureF = if (curMode == CameraMode.PORTRAIT) curAperture else 16f,
                        style = curStyle,
                        studioLight = curStudio,
                        invertFocusToBackground = curInvert,
                        isLivePreview = true
                    )
                }
                _bokehStatus.value = res.status
                res.bitmap
            } else {
                _bokehStatus.value = BokehEngineStatus.SUBJECT_READY
                afterBeauty
            }
            if (afterBokeh !== afterBeauty) afterBeauty.recycle()

            val graded = if (curMood != MoodProfile.IPHONE_NATURAL || curStudio || curAuto) {
                ColorScienceEngine.applyAdjustments(
                    afterBokeh,
                    EditParams(mood = curMood, autoTune = curAuto, studioLight = curStudio),
                    isLivePreview = true
                )
            } else afterBokeh
            if (graded !== afterBokeh) afterBokeh.recycle()

            _livePreviewBitmap.value = graded
        } catch (_: Exception) {
            runCatching { if (!frame.isRecycled) frame.recycle() }
        }
    }

    fun refreshGallery() {
        viewModelScope.launch {
            _recentPhotos.value = storage.loadRecentCaptures()
        }
    }

    fun setMode(newMode: CameraMode) {
        _mode.value = newMode
        when (newMode) {
            CameraMode.STREET -> _mood.value = MoodProfile.VIVO_TEXTURED
            CameraMode.PRO -> _pro.update { it.copy(manualEnabled = true) }
            else -> _pro.update { it.copy(manualEnabled = false) }
        }
        syncLivePipelineFlag()
    }

    fun setMood(profile: MoodProfile) {
        _mood.value = profile
        syncLivePipelineFlag()
    }

    fun cycleFlash() {
        val next = when (_flashMode.value) {
            FlashModeOption.OFF -> FlashModeOption.AUTO
            FlashModeOption.AUTO -> FlashModeOption.ON
            FlashModeOption.ON -> FlashModeOption.OFF
        }
        _flashMode.value = next
        engine.setFlashMode(next)
    }

    fun cycleAspectRatio() {
        _aspectRatio.value = when (_aspectRatio.value) {
            AspectRatioOption.RATIO_4_3 -> AspectRatioOption.RATIO_16_9
            AspectRatioOption.RATIO_16_9 -> AspectRatioOption.RATIO_1_1
            AspectRatioOption.RATIO_1_1 -> AspectRatioOption.RATIO_4_3
        }
    }

    fun cycleTimer() {
        _timerSeconds.value = when (_timerSeconds.value) {
            0 -> 3
            3 -> 10
            else -> 0
        }
    }

    fun toggleCameraFacing() {
        _isFrontCamera.value = !_isFrontCamera.value
        _selectedFocal.value = VIVO_IPHONE_FOCAL_PRESETS[1]
        bokehEngine.resetLiveTemporalState()
    }

    fun selectFocal(preset: FocalPreset) {
        _selectedFocal.value = preset
        val target = preset.zoomMultiplier.coerceIn(_capabilities.value.minZoom, _capabilities.value.maxZoom)
        engine.setZoomRatio(target)
    }

    fun updateZoomFromCamera(z: Float) {
        _currentZoom.value = z
    }

    fun setAperture(f: Float) {
        _apertureF.value = f.coerceIn(1.2f, 16f)
    }

    fun setBokehStyle(style: BokehStyle) {
        _bokehStyle.value = style
    }

    fun toggleStudioLight() {
        _studioLight.value = !_studioLight.value
        syncLivePipelineFlag()
    }

    fun toggleFocusBackground() {
        _focusBackground.value = !_focusBackground.value
    }

    fun toggleAutoColor() {
        _autoColorEnabled.value = !_autoColorEnabled.value
        syncLivePipelineFlag()
    }

    fun toggleStabilization() {
        _stabilizationEnabled.value = !_stabilizationEnabled.value
    }

    fun updateBeauty(transform: (BeautyParams) -> BeautyParams) {
        _beauty.value = transform(_beauty.value)
        syncLivePipelineFlag()
    }

    fun updatePro(transform: (ProControlsState) -> ProControlsState) {
        val updated = transform(_pro.value)
        _pro.value = updated
        if (!updated.manualEnabled) {
            engine.applyExposureBias(updated.evBias)
        }
    }

    fun updateCapabilities(caps: HardwareCapabilities) {
        _capabilities.value = caps
    }

    fun setShowGallery(show: Boolean) {
        _showGallery.value = show
        if (show) refreshGallery()
    }

    fun setShowSettings(show: Boolean) {
        _showSettings.value = show
    }

    fun capturePhoto() {
        if (_isCapturing.value) return
        viewModelScope.launch {
            val delaySec = _timerSeconds.value
            if (delaySec > 0) {
                for (sec in delaySec downTo 1) {
                    _countdownRemaining.value = sec
                    delay(1000)
                }
                _countdownRemaining.value = 0
            }
            _isCapturing.value = true
            val curStabilize = _stabilizationEnabled.value
            val curAutoColor = _autoColorEnabled.value
            // Real anti-shake guard: wait briefly for a natural micro-steady moment before firing shutter
            if (curStabilize) {
                stabilizationMonitor.waitForSteadyMoment(maxWaitMs = 520L)
            }
            _captureFlashTrigger.value = System.currentTimeMillis()
            hapticTick()

            val currentMode = _mode.value
            val curMood = _mood.value
            val curAperture = _apertureF.value
            val curBokehStyle = _bokehStyle.value
            val curFocal = _selectedFocal.value
            val curSettings = settings.value
            val front = _isFrontCamera.value
            val caps = _capabilities.value
            val proSnap = _pro.value

            try {
                // Real 3-frame Night Burst fusion when Night mode is selected without vendor Night extension
                val useSoftwareBurst = currentMode == CameraMode.NIGHT && !caps.supportsHardwareNight
                val baseBitmap = if (useSoftwareBurst) {
                    val tempFiles = mutableListOf<File>()
                    val frames = mutableListOf<Bitmap>()
                    repeat(3) {
                        val f = storage.createTempCaptureFile()
                        tempFiles.add(f)
                        engine.takePhotoToFile(f)
                        storage.loadBitmapFromFile(f, maxDim = 1600, mirrorHorizontal = front && curSettings.mirrorFrontCamera)
                            ?.let { frames.add(it) }
                    }
                    tempFiles.forEach { it.delete() }
                    withContext(Dispatchers.Default) {
                        val fused = ColorScienceEngine.fuseBurstFrames(frames)
                        frames.forEach { if (it !== fused) it.recycle() }
                        fused
                    }
                } else {
                    val tempFile = storage.createTempCaptureFile()
                    engine.takePhotoToFile(tempFile)
                    val loaded = storage.loadBitmapFromFile(
                        tempFile,
                        maxDim = 2200,
                        mirrorHorizontal = front && curSettings.mirrorFrontCamera
                    )
                    tempFile.delete()
                    loaded ?: error("تعذر قراءة الصورة الملتقطة")
                }

                // Crop cleanly to 1:1 if square mode selected
                val aspectCropped = if (_aspectRatio.value == AspectRatioOption.RATIO_1_1) {
                    val side = minOf(baseBitmap.width, baseBitmap.height)
                    val x0 = (baseBitmap.width - side) / 2
                    val y0 = (baseBitmap.height - side) / 2
                    Bitmap.createBitmap(baseBitmap, x0, y0, side, side).also {
                        if (it !== baseBitmap) baseBitmap.recycle()
                    }
                } else baseBitmap

                val curBeauty = _beauty.value
                val curStudio = _studioLight.value
                val curInvert = _focusBackground.value

                val afterBeauty = if (curBeauty.isActive) {
                    withContext(Dispatchers.Default) {
                        BeautyRetouchEngine.applyBeauty(aspectCropped, curBeauty, isPreview = false)
                    }
                } else aspectCropped

                val usePortraitSoftware = currentMode == CameraMode.PORTRAIT || curStudio
                var subjectFoundOnCapture = true
                val afterBokeh = if (usePortraitSoftware) {
                    val res = bokehEngine.applyPortraitBokehWithStatus(
                        src = afterBeauty,
                        apertureF = if (currentMode == CameraMode.PORTRAIT) curAperture else 16f,
                        style = curBokehStyle,
                        studioLight = curStudio,
                        invertFocusToBackground = curInvert,
                        isLivePreview = false
                    )
                    subjectFoundOnCapture = res.subjectDetected
                    res.bitmap
                } else afterBeauty

                val autoEdit = EditParams(
                    mood = curMood,
                    exposure = if (currentMode == CameraMode.NIGHT) 0.18f else if (proSnap.manualEnabled) 0f else proSnap.evBias * 0.18f,
                    brilliance = if (currentMode == CameraMode.HDR) 0.28f else 0.08f,
                    highlights = if (currentMode == CameraMode.HDR) 0.35f else 0.12f,
                    shadows = if (currentMode == CameraMode.HDR || currentMode == CameraMode.NIGHT) 0.32f else 0.08f,
                    sharpness = when {
                        currentMode == CameraMode.STREET -> 0.36f
                        curStabilize -> 0.28f
                        else -> 0.20f
                    },
                    autoTune = curAutoColor,
                    bokehEnabled = currentMode == CameraMode.PORTRAIT && subjectFoundOnCapture,
                    apertureF = curAperture,
                    bokehStyle = curBokehStyle,
                    studioLight = curStudio,
                    focusBackground = curInvert,
                    beautySmooth = curBeauty.smooth,
                    beautyRadiance = curBeauty.radiance,
                    beautyEvenTone = curBeauty.evenTone,
                    beautyClarity = curBeauty.clarity,
                    exifFrameEnabled = curSettings.exifFrameByDefault
                )

                val graded = withContext(Dispatchers.Default) {
                    ColorScienceEngine.applyAdjustments(afterBokeh, autoEdit, isLivePreview = false)
                }

                val exif = ExifMetadata(
                    model = "${Build.MANUFACTURER.uppercase(Locale.US)} • ${currentMode.tag}",
                    focalLengthMm = "${curFocal.mm}mm",
                    aperture = "f/%.1f".format(Locale.US, if (currentMode == CameraMode.PORTRAIT) curAperture else 1.6f),
                    shutterSpeed = formatShutter(proSnap.shutterNs),
                    iso = "ISO ${if (proSnap.manualEnabled) proSnap.iso else 64}",
                    dateText = SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.US).format(Date()),
                    moodLabel = curMood.labelAr
                )

                val finalBmp = if (curSettings.exifFrameByDefault) {
                    withContext(Dispatchers.Default) {
                        ColorScienceEngine.renderExifFrame(graded, exif, curSettings.watermarkTitle)
                    }
                } else graded

                storage.saveBitmapToAppAndGallery(finalBmp, exif, saveToGallery = true)
                if (afterBeauty !== aspectCropped) afterBeauty.recycle()
                if (afterBokeh !== afterBeauty) afterBokeh.recycle()
                if (graded !== finalBmp) graded.recycle()
                if (finalBmp !== aspectCropped) finalBmp.recycle()

                refreshGallery()
                _snackbar.tryEmit(
                    when {
                        useSoftwareBurst -> "تم حفظ صورة ليلية مدمجة من 3 إطارات في المعرض"
                        usePortraitSoftware && !subjectFoundOnCapture -> "تم حفظ الصورة (لم يُكتشف عنصر بارز للعزل)"
                        usePortraitSoftware -> "تم حفظ البورتريه بعزل f/%.1f في المعرض".format(Locale.US, curAperture)
                        else -> "تم حفظ الصورة بأسلوب «${curMood.labelAr}» في المعرض"
                    }
                )
            } catch (e: Exception) {
                _snackbar.tryEmit("فشل الالتقاط: ${e.message ?: "حاول مرة أخرى"}")
            } finally {
                _isCapturing.value = false
            }
        }
    }

    // Darkroom Editor
    fun openInEditor(photo: CapturedPhoto) {
        _showGallery.value = false
        viewModelScope.launch {
            _editor.value = EditorUiState(sourcePhoto = photo, isProcessing = true)
            val file = photo.filePath?.let { File(it) }
            val loaded = when {
                file != null && file.exists() -> storage.loadBitmapFromFile(file, maxDim = 1600)
                else -> storage.importBitmapFromUri(photo.uri, maxDim = 1600)?.first
            }
            if (loaded == null) {
                _editor.value = EditorUiState()
                _snackbar.tryEmit("تعذر فتح الصورة للتعديل")
                return@launch
            }
            val initial = EditParams(mood = MoodProfile.IPHONE_NATURAL, sharpness = 0.1f)
            val hist = withContext(Dispatchers.Default) { ColorScienceEngine.computeHistogram(loaded) }
            _editor.value = EditorUiState(
                sourcePhoto = photo,
                baseBitmap = loaded,
                previewBitmap = loaded,
                params = initial,
                isProcessing = false,
                histogram = hist
            )
        }
    }

    fun importFromPhotoPicker(uri: Uri) {
        _showGallery.value = false
        viewModelScope.launch {
            _editor.value = EditorUiState(isProcessing = true)
            val imported = storage.importBitmapFromUri(uri, maxDim = 1600)
            if (imported == null) {
                _editor.value = EditorUiState()
                _snackbar.tryEmit("تعذر استيراد الصورة")
                return@launch
            }
            val (bmp, exif) = imported
            val photo = CapturedPhoto(
                id = "IMPORT_${System.currentTimeMillis()}",
                uri = uri,
                filePath = null,
                timestampMs = System.currentTimeMillis(),
                exif = exif
            )
            val hist = withContext(Dispatchers.Default) { ColorScienceEngine.computeHistogram(bmp) }
            _editor.value = EditorUiState(
                sourcePhoto = photo,
                baseBitmap = bmp,
                previewBitmap = bmp,
                params = EditParams(sharpness = 0.1f),
                isProcessing = false,
                histogram = hist
            )
        }
    }

    fun updateEditParams(transform: (EditParams) -> EditParams) {
        val current = _editor.value
        val base = current.baseBitmap ?: return
        val nextParams = transform(current.params)
        _editor.update { it.copy(params = nextParams) }

        previewRenderJob?.cancel()
        previewRenderJob = viewModelScope.launch {
            delay(40)
            _editor.update { it.copy(isProcessing = true) }
            val result = withContext(Dispatchers.Default) {
                val bp = BeautyParams(
                    smooth = nextParams.beautySmooth,
                    radiance = nextParams.beautyRadiance,
                    evenTone = nextParams.beautyEvenTone,
                    clarity = nextParams.beautyClarity
                )
                val afterBeauty = if (bp.isActive) BeautyRetouchEngine.applyBeauty(base, bp, isPreview = false) else base
                val afterBokeh = if (nextParams.bokehEnabled || nextParams.studioLight) {
                    bokehEngine.applyPortraitBokeh(
                        src = afterBeauty,
                        apertureF = if (nextParams.bokehEnabled) nextParams.apertureF else 14f,
                        style = nextParams.bokehStyle,
                        studioLight = nextParams.studioLight,
                        invertFocusToBackground = nextParams.focusBackground,
                        isLivePreview = false
                    )
                } else afterBeauty
                if (afterBeauty !== base && afterBokeh !== afterBeauty) afterBeauty.recycle()
                val graded = ColorScienceEngine.applyAdjustments(afterBokeh, nextParams, isLivePreview = false)
                if (afterBokeh !== base) afterBokeh.recycle()
                val exif = current.sourcePhoto?.exif ?: ExifMetadata()
                if (nextParams.exifFrameEnabled) {
                    val framed = ColorScienceEngine.renderExifFrame(
                        graded,
                        exif.copy(
                            aperture = "f/%.1f".format(Locale.US, nextParams.apertureF),
                            moodLabel = nextParams.mood.labelAr
                        ),
                        settings.value.watermarkTitle
                    )
                    graded.recycle()
                    framed
                } else graded
            }
            val hist = withContext(Dispatchers.Default) { ColorScienceEngine.computeHistogram(result) }
            _editor.update { it.copy(previewBitmap = result, isProcessing = false, histogram = hist) }
        }
    }

    fun setEditorShowBefore(showBefore: Boolean) {
        _editor.update { it.copy(showBefore = showBefore) }
    }

    fun saveEditedCopy() {
        val state = _editor.value
        val bmp = state.previewBitmap ?: return
        val srcPhoto = state.sourcePhoto ?: return
        if (state.isSaving) return
        viewModelScope.launch {
            _editor.update { it.copy(isSaving = true) }
            val exif = srcPhoto.exif.copy(
                moodLabel = state.params.mood.labelAr,
                aperture = if (state.params.bokehEnabled) "f/%.1f".format(Locale.US, state.params.apertureF) else srcPhoto.exif.aperture
            )
            storage.saveBitmapToAppAndGallery(bmp, exif, saveToGallery = true)
            refreshGallery()
            _editor.update { it.copy(isSaving = false) }
            _snackbar.tryEmit("تم حفظ النسخة المعدّلة في المعرض")
        }
    }

    fun shareEditedPhoto(onIntent: (Intent) -> Unit) {
        val bmp = _editor.value.previewBitmap ?: return
        viewModelScope.launch {
            val intent = storage.buildShareIntent(bmp, "CameraMood_${System.currentTimeMillis()}")
            onIntent(intent)
        }
    }

    fun closeEditor() {
        previewRenderJob?.cancel()
        _editor.value = EditorUiState()
    }

    fun deletePhoto(photo: CapturedPhoto) {
        viewModelScope.launch {
            storage.deleteCapture(photo)
            refreshGallery()
            _snackbar.tryEmit("تم حذف الصورة من سجل التطبيق")
        }
    }

    // Settings mutations
    fun setGridMode(mode: GridMode) = viewModelScope.launch { prefsStore.setGridMode(mode) }
    fun setShowLevel(enabled: Boolean) = viewModelScope.launch { prefsStore.setShowLevel(enabled) }
    fun setMirrorFront(enabled: Boolean) = viewModelScope.launch { prefsStore.setMirrorFront(enabled) }
    fun setExifFrameDefault(enabled: Boolean) = viewModelScope.launch { prefsStore.setExifFrameDefault(enabled) }
    fun setWatermarkTitle(title: String) = viewModelScope.launch { prefsStore.setWatermarkTitle(title) }
    fun setPreferHwExt(enabled: Boolean) = viewModelScope.launch { prefsStore.setPreferHardwareExtensions(enabled) }
    fun setShowHistogram(enabled: Boolean) = viewModelScope.launch { prefsStore.setShowHistogram(enabled) }

    fun formatShutter(ns: Long): String {
        val sec = ns / 1_000_000_000.0
        return if (sec >= 0.8) "%.1fs".format(Locale.US, sec)
        else "1/${(1.0 / sec.coerceAtLeast(0.0001)).toInt().coerceAtLeast(1)}s"
    }

    private fun hapticTick() {
        runCatching {
            val appCtx = getApplication<Application>()
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appCtx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appCtx.getSystemService(Vibrator::class.java)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createOneShot(24, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }
}
