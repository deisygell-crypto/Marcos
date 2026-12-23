package com.example.ui.images

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.MediaHelper
import com.example.core.isFirebaseReady
import com.example.data.ai.DEFAULT_POLLINATIONS_IMAGE_MODELS
import com.example.data.ai.ImageAspectOption
import com.example.data.ai.OfuqAiRepository
import com.example.data.local.GeneratedImageEntity
import com.example.data.local.OfuqLocalRepository
import com.example.data.settings.ImageEngine
import com.example.data.settings.UserSettingsRepository
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val TAG = "ImageStudioViewModel"

enum class ImageStudioMode(val labelAr: String) {
    GENERATE("توليد صورة"),
    EDIT("تعديل صورة")
}

data class StyleChip(val labelAr: String, val promptSuffix: String)

val IMAGE_STYLE_CHIPS = listOf(
    StyleChip("واقعي", ", ultra photorealistic, cinematic natural lighting, 8k detail"),
    StyleChip("سينمائي", ", dramatic cinematic film still, depth of field, moody color grading"),
    StyleChip("ثلاثي الأبعاد", ", sleek 3D render, octane lighting, smooth materials"),
    StyleChip("رسم رقمي", ", crisp digital concept art illustration, rich atmosphere"),
    StyleChip("أنمي", ", vibrant high-quality anime art style, expressive lighting"),
    StyleChip("شعار حديث", ", minimalist modern flat vector emblem logo, clean dark background")
)

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(
        val bitmap: Bitmap,
        val prompt: String,
        val isEdited: Boolean,
        val modelUsed: String = "",
        val seed: Int = 0
    ) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

class ImageStudioViewModel(
    application: Application,
    private val aiRepo: OfuqAiRepository,
    private val localRepo: OfuqLocalRepository,
    private val settingsRepo: UserSettingsRepository
) : AndroidViewModel(application) {

    private val _mode = MutableStateFlow(ImageStudioMode.GENERATE)
    val mode: StateFlow<ImageStudioMode> = _mode.asStateFlow()

    private val _prompt = MutableStateFlow("")
    val prompt: StateFlow<String> = _prompt.asStateFlow()

    private val _negativePrompt = MutableStateFlow("")
    val negativePrompt: StateFlow<String> = _negativePrompt.asStateFlow()

    private val _selectedAspect = MutableStateFlow(ImageAspectOption.SQUARE)
    val selectedAspect: StateFlow<ImageAspectOption> = _selectedAspect.asStateFlow()

    private val _selectedStyle = MutableStateFlow<StyleChip?>(null)
    val selectedStyle: StateFlow<StyleChip?> = _selectedStyle.asStateFlow()

    private val _sourceBitmap = MutableStateFlow<Bitmap?>(null)
    val sourceBitmap: StateFlow<Bitmap?> = _sourceBitmap.asStateFlow()

    private val _uiState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val uiState: StateFlow<ImageGenUiState> = _uiState.asStateFlow()

    private val _freeImageModels = MutableStateFlow(DEFAULT_POLLINATIONS_IMAGE_MODELS)
    val freeImageModels: StateFlow<List<String>> = _freeImageModels.asStateFlow()

    private val _isRefreshingImageModels = MutableStateFlow(false)
    val isRefreshingImageModels: StateFlow<Boolean> = _isRefreshingImageModels.asStateFlow()

    val imageEngine: StateFlow<ImageEngine> = settingsRepo.settings
        .map { it.imageEngine }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            if (isFirebaseReady) ImageEngine.GEMINI_NANO else ImageEngine.POLLINATIONS
        )

    val selectedPollinationsModel: StateFlow<String> = settingsRepo.settings
        .map { it.pollinationsImageModel }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "flux")

    val enhancePrompt: StateFlow<Boolean> = settingsRepo.settings
        .map { it.enhanceImagePrompt }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val savedImages: StateFlow<List<GeneratedImageEntity>> = localRepo.generatedImages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshFreeImageModels(forceRefresh = false)
    }

    fun refreshFreeImageModels(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _isRefreshingImageModels.value = true
            try {
                _freeImageModels.value = aiRepo.getLiveFreeImageModels(forceRefresh)
            } finally {
                _isRefreshingImageModels.value = false
            }
        }
    }

    fun selectPollinationsImageModel(modelId: String) {
        viewModelScope.launch {
            settingsRepo.updatePollinationsImageModel(modelId)
        }
    }

    fun toggleEnhancePrompt() {
        viewModelScope.launch {
            val current = settingsRepo.settings.first().enhanceImagePrompt
            settingsRepo.updateEnhanceImagePrompt(!current)
        }
    }

    fun updateNegativePrompt(value: String) {
        _negativePrompt.value = value
    }

    fun selectMode(mode: ImageStudioMode) {
        _mode.value = mode
        if (_uiState.value is ImageGenUiState.Error) _uiState.value = ImageGenUiState.Idle
    }

    fun selectImageEngine(engine: ImageEngine) {
        viewModelScope.launch {
            settingsRepo.updateImageEngine(engine)
        }
    }

    fun updatePrompt(value: String) {
        _prompt.value = value
    }

    fun selectAspect(option: ImageAspectOption) {
        _selectedAspect.value = option
    }

    fun toggleStyle(chip: StyleChip) {
        _selectedStyle.value = if (_selectedStyle.value == chip) null else chip
    }

    fun loadSourceImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val bitmap = MediaHelper.decodeSampledBitmap(getApplication(), uri, maxDim = 1024)
            _sourceBitmap.value = bitmap
            if (bitmap != null) {
                _mode.value = ImageStudioMode.EDIT
            }
        }
    }

    fun editExistingBitmap(bitmap: Bitmap) {
        _sourceBitmap.value = bitmap
        _mode.value = ImageStudioMode.EDIT
        _prompt.value = ""
    }

    fun loadSavedImageForEdit(entity: GeneratedImageEntity) {
        viewModelScope.launch {
            val bmp = MediaHelper.loadBitmapFromPath(entity.imagePath)
            if (bmp != null) {
                _uiState.value = ImageGenUiState.Success(bmp, entity.prompt, entity.isEdited)
            }
        }
    }

    fun deleteSavedImage(id: Long) {
        viewModelScope.launch {
            localRepo.deleteGeneratedImage(id)
        }
    }

    fun runAction() {
        val rawPrompt = _prompt.value.trim()
        if (rawPrompt.isEmpty()) return

        val currentMode = _mode.value
        val aspect = _selectedAspect.value
        val styleSuffix = if (currentMode == ImageStudioMode.GENERATE) {
            _selectedStyle.value?.promptSuffix.orEmpty()
        } else ""

        if (currentMode == ImageStudioMode.EDIT) {
            val src = _sourceBitmap.value
            if (src == null) {
                _uiState.value = ImageGenUiState.Error("اختر صورة من جهازك أولاً لبدء التعديل.")
                return
            }
            executeImageTask(isEdit = true, finalPrompt = rawPrompt, aspect = aspect, source = src)
        } else {
            executeImageTask(isEdit = false, finalPrompt = rawPrompt + styleSuffix, aspect = aspect, source = null)
        }
    }

    fun generateVariation() {
        val currentPrompt = when (val s = _uiState.value) {
            is ImageGenUiState.Success -> s.prompt
            else -> _prompt.value.trim()
        }
        if (currentPrompt.isBlank()) return
        executeImageTask(
            isEdit = false,
            finalPrompt = currentPrompt,
            aspect = _selectedAspect.value,
            source = null,
            forcedSeed = Random.nextInt(1, 999_999)
        )
    }

    private fun executeImageTask(
        isEdit: Boolean,
        finalPrompt: String,
        aspect: ImageAspectOption,
        source: Bitmap?,
        forcedSeed: Int? = null
    ) {
        viewModelScope.launch {
            _uiState.value = ImageGenUiState.Loading
            try {
                val activeSettings = settingsRepo.settings.first()
                val activeEngine = activeSettings.imageEngine
                val result = if (isEdit && source != null) {
                    aiRepo.editImage(source, finalPrompt, aspect, activeEngine)
                } else {
                    aiRepo.generateImage(
                        prompt = finalPrompt,
                        aspectOption = aspect,
                        engine = activeEngine,
                        preferredModel = activeSettings.pollinationsImageModel,
                        enhancePrompt = activeSettings.enhanceImagePrompt,
                        negativePrompt = _negativePrompt.value.trim(),
                        forcedSeed = forcedSeed
                    )
                }

                val path = MediaHelper.saveBitmapInternally(getApplication(), result.bitmap, "ofuq_gen")
                localRepo.saveGeneratedImage(
                    prompt = finalPrompt,
                    imagePath = path,
                    isEdited = isEdit,
                    aspectRatio = aspect.ratioKey
                )

                _uiState.value = ImageGenUiState.Success(
                    bitmap = result.bitmap,
                    prompt = finalPrompt,
                    isEdited = isEdit,
                    modelUsed = result.modelUsed,
                    seed = result.seed
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image task timed out", e)
                _uiState.value = ImageGenUiState.Error("انتهت مهلة توليد الصورة (60 ثانية). حاول مرة أخرى.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Image quota exceeded", e)
                _uiState.value = ImageGenUiState.Error(
                    "تم تجاوز حصة Nano Banana. بدّل المحرك إلى (مفتوح مجاني - Pollinations) أعلاه لتوليد صور مجاناً."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation/editing failed", e)
                _uiState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "تعذر إنشاء أو تعديل الصورة."
                )
            }
        }
    }

    fun saveToGallery(bitmap: Bitmap, prompt: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = MediaHelper.saveBitmapToGallery(getApplication(), bitmap, "ofuq_${prompt.take(20)}")
            onResult(ok)
        }
    }

    fun shareBitmap(bitmap: Bitmap, caption: String) {
        viewModelScope.launch {
            MediaHelper.shareBitmap(getApplication(), bitmap, caption)
        }
    }
}
