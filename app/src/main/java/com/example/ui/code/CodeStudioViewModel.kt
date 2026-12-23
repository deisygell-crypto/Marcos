package com.example.ui.code

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.OfuqAiRepository
import com.example.data.local.CodeSnippetEntity
import com.example.data.local.OfuqLocalRepository
import com.example.data.settings.UserSettingsRepository
import com.example.ui.components.extractFirstHtmlBlock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CodeStudioViewModel"

val CODE_LANGUAGES = listOf(
    "HTML/CSS/JS",
    "Kotlin/Compose",
    "Python",
    "Flutter/Dart",
    "JavaScript",
    "SQL",
    "C++"
)

val CODE_ACTIONS = listOf(
    "بناء كامل",
    "إصلاح الأخطاء",
    "تطوير وتحسين",
    "شرح الكود"
)

sealed interface CodeUiState {
    data object Idle : CodeUiState
    data object Loading : CodeUiState
    data class Streaming(val output: String) : CodeUiState
    data class Success(val output: String, val htmlPreview: String?) : CodeUiState
    data class Error(val message: String) : CodeUiState
}

class CodeStudioViewModel(
    private val aiRepo: OfuqAiRepository,
    private val localRepo: OfuqLocalRepository,
    private val settingsRepo: UserSettingsRepository
) : ViewModel() {

    private val _selectedLanguage = MutableStateFlow(CODE_LANGUAGES.first())
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _selectedAction = MutableStateFlow(CODE_ACTIONS.first())
    val selectedAction: StateFlow<String> = _selectedAction.asStateFlow()

    private val _prompt = MutableStateFlow("")
    val prompt: StateFlow<String> = _prompt.asStateFlow()

    private val _uiState = MutableStateFlow<CodeUiState>(CodeUiState.Idle)
    val uiState: StateFlow<CodeUiState> = _uiState.asStateFlow()

    private val _showPreview = MutableStateFlow(false)
    val showPreview: StateFlow<Boolean> = _showPreview.asStateFlow()

    val savedSnippets: StateFlow<List<CodeSnippetEntity>> = localRepo.codeSnippets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var activeJob: Job? = null

    fun selectLanguage(lang: String) {
        _selectedLanguage.value = lang
    }

    fun selectAction(action: String) {
        _selectedAction.value = action
    }

    fun updatePrompt(value: String) {
        _prompt.value = value
    }

    fun togglePreview() {
        _showPreview.value = !_showPreview.value
    }

    fun stopGeneration() {
        activeJob?.cancel()
        val current = _uiState.value
        if (current is CodeUiState.Streaming && current.output.isNotBlank()) {
            _uiState.value = CodeUiState.Success(current.output, extractFirstHtmlBlock(current.output))
        } else {
            _uiState.value = CodeUiState.Idle
        }
    }

    fun generateCode(overridePrompt: String? = null) {
        val finalPrompt = (overridePrompt ?: _prompt.value).trim()
        if (finalPrompt.isEmpty()) return
        if (overridePrompt != null) _prompt.value = overridePrompt

        activeJob?.cancel()
        _showPreview.value = false
        _uiState.value = CodeUiState.Loading

        val language = _selectedLanguage.value
        val action = _selectedAction.value

        activeJob = viewModelScope.launch {
            try {
                val settings = settingsRepo.settings.first()
                val output = aiRepo.streamCodeGeneration(
                    settings = settings,
                    language = language,
                    action = action,
                    prompt = finalPrompt,
                    onDelta = { partial ->
                        _uiState.value = CodeUiState.Streaming(partial)
                    }
                )
                if (output.isNotBlank()) {
                    _uiState.value = CodeUiState.Success(
                        output = output,
                        htmlPreview = extractFirstHtmlBlock(output)
                    )
                } else {
                    _uiState.value = CodeUiState.Error("لم يُرجع النموذج أي كود. حاول توضيح المطلوب أكثر.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Code generation timed out", e)
                _uiState.value = CodeUiState.Error("انتهت مهلة توليد الكود. حاول مرة أخرى أو قسّم الطلب إلى أجزاء أصغر.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Code generation failed", e)
                _uiState.value = CodeUiState.Error(e.localizedMessage ?: "فشل توليد الكود.")
            }
        }
    }

    fun saveCurrentOutput(onSaved: () -> Unit) {
        val output = when (val s = _uiState.value) {
            is CodeUiState.Success -> s.output
            else -> return
        }
        val title = _prompt.value.trim().ifBlank { _selectedLanguage.value }.take(60)
        viewModelScope.launch {
            localRepo.saveCodeSnippet(
                title = title,
                language = _selectedLanguage.value,
                action = _selectedAction.value,
                prompt = _prompt.value.trim(),
                output = output
            )
            onSaved()
        }
    }

    fun loadSnippet(snippet: CodeSnippetEntity) {
        _selectedLanguage.value = snippet.language
        _selectedAction.value = snippet.action
        _prompt.value = snippet.prompt
        _showPreview.value = false
        _uiState.value = CodeUiState.Success(
            output = snippet.output,
            htmlPreview = extractFirstHtmlBlock(snippet.output)
        )
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch {
            localRepo.deleteCodeSnippet(id)
        }
    }
}
