package com.example.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.MediaHelper
import com.example.data.ai.DEFAULT_POLLINATIONS_IMAGE_MODELS
import com.example.data.ai.DEFAULT_POLLINATIONS_TEXT_MODELS
import com.example.data.ai.OfuqAiRepository
import com.example.data.local.OfuqLocalRepository
import com.example.data.settings.AiProvider
import com.example.data.settings.ImageEngine
import com.example.data.settings.ModelDepth
import com.example.data.settings.PersonaPreset
import com.example.data.settings.UserSettings
import com.example.data.settings.UserSettingsRepository
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    application: Application,
    private val settingsRepo: UserSettingsRepository,
    private val localRepo: OfuqLocalRepository,
    private val aiRepo: OfuqAiRepository
) : AndroidViewModel(application) {

    val settings: StateFlow<UserSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _freeTextModels = MutableStateFlow(DEFAULT_POLLINATIONS_TEXT_MODELS)
    val freeTextModels: StateFlow<List<String>> = _freeTextModels.asStateFlow()

    private val _freeImageModels = MutableStateFlow(DEFAULT_POLLINATIONS_IMAGE_MODELS)
    val freeImageModels: StateFlow<List<String>> = _freeImageModels.asStateFlow()

    private val _isRefreshingModels = MutableStateFlow(false)
    val isRefreshingModels: StateFlow<Boolean> = _isRefreshingModels.asStateFlow()

    init {
        refreshAllFreeModels(forceRefresh = false)
    }

    fun refreshAllFreeModels(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _isRefreshingModels.value = true
            try {
                _freeTextModels.value = aiRepo.getLiveFreeTextModels(forceRefresh)
                _freeImageModels.value = aiRepo.getLiveFreeImageModels(forceRefresh)
            } finally {
                _isRefreshingModels.value = false
            }
        }
    }

    fun selectProvider(provider: AiProvider) {
        viewModelScope.launch { settingsRepo.updateProvider(provider) }
    }

    fun selectImageEngine(engine: ImageEngine) {
        viewModelScope.launch { settingsRepo.updateImageEngine(engine) }
    }

    fun updatePollinationsImageModel(modelId: String) {
        viewModelScope.launch { settingsRepo.updatePollinationsImageModel(modelId) }
    }

    fun updateEnhanceImagePrompt(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.updateEnhanceImagePrompt(enabled) }
    }

    fun updateApiKey(provider: AiProvider, key: String) {
        viewModelScope.launch { settingsRepo.updateApiKey(provider, key) }
    }

    fun updateModelId(provider: AiProvider, modelId: String) {
        viewModelScope.launch { settingsRepo.updateModelId(provider, modelId) }
    }

    fun updateCustomBaseUrl(url: String) {
        viewModelScope.launch { settingsRepo.updateCustomBaseUrl(url) }
    }

    fun selectPreset(preset: PersonaPreset) {
        viewModelScope.launch {
            settingsRepo.updateSystemInstruction(preset.instruction, preset.id)
        }
    }

    fun updateCustomInstruction(text: String) {
        viewModelScope.launch {
            settingsRepo.updateSystemInstruction(text, presetId = "custom")
        }
    }

    fun updateModelDepth(depth: ModelDepth) {
        viewModelScope.launch {
            settingsRepo.updateModelDepth(depth)
        }
    }

    fun updateTemperature(value: Float) {
        viewModelScope.launch {
            settingsRepo.updateTemperature(value)
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepo.updateThemeMode(mode)
        }
    }

    fun clearAllLocalData(onDone: () -> Unit) {
        viewModelScope.launch {
            localRepo.clearAllLocalData()
            MediaHelper.clearSavedImagesDir(getApplication())
            onDone()
        }
    }
}
