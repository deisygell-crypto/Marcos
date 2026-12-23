package com.example.ui.chat

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.MediaHelper
import com.example.data.ai.DEFAULT_POLLINATIONS_TEXT_MODELS
import com.example.data.ai.OfuqAiRepository
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.OfuqLocalRepository
import com.example.data.settings.AiProvider
import com.example.data.settings.UserSettings
import com.example.data.settings.UserSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ChatViewModel"

sealed interface ChatStreamState {
    data object Idle : ChatStreamState
    data object WaitingFirstToken : ChatStreamState
    data class Streaming(val partialText: String) : ChatStreamState
}

class ChatViewModel(
    application: Application,
    private val localRepo: OfuqLocalRepository,
    private val settingsRepo: UserSettingsRepository,
    private val aiRepo: OfuqAiRepository
) : AndroidViewModel(application) {

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    val activeSettings: StateFlow<UserSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _freeTextModels = MutableStateFlow(DEFAULT_POLLINATIONS_TEXT_MODELS)
    val freeTextModels: StateFlow<List<String>> = _freeTextModels.asStateFlow()

    private val _isRefreshingModels = MutableStateFlow(false)
    val isRefreshingModels: StateFlow<Boolean> = _isRefreshingModels.asStateFlow()

    private val _activeModelLabel = MutableStateFlow<String?>(null)
    val activeModelLabel: StateFlow<String?> = _activeModelLabel.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    val conversations: StateFlow<List<ConversationEntity>> = combine(
        localRepo.conversations,
        _historySearchQuery
    ) { list, query ->
        if (query.isBlank()) list
        else list.filter { it.title.contains(query.trim(), ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else localRepo.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _streamState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
    val streamState: StateFlow<ChatStreamState> = _streamState.asStateFlow()

    private val _attachedBitmap = MutableStateFlow<Bitmap?>(null)
    val attachedBitmap: StateFlow<Bitmap?> = _attachedBitmap.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private var activeJob: Job? = null

    init {
        refreshFreeModels(forceRefresh = false)
    }

    fun refreshFreeModels(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _isRefreshingModels.value = true
            try {
                _freeTextModels.value = aiRepo.getLiveFreeTextModels(forceRefresh)
            } finally {
                _isRefreshingModels.value = false
            }
        }
    }

    fun selectQuickProviderAndModel(provider: AiProvider, modelId: String? = null) {
        viewModelScope.launch {
            settingsRepo.updateProvider(provider)
            if (!modelId.isNullOrBlank()) {
                settingsRepo.updateModelId(provider, modelId)
            }
        }
    }

    fun buildConversationExportText(): String {
        val list = messages.value
        if (list.isEmpty()) return ""
        return buildString {
            appendLine("# محادثة أفق AI")
            appendLine()
            list.forEach { msg ->
                val speaker = if (msg.role == "user") "أنت" else "أفق AI"
                appendLine("### $speaker")
                appendLine(msg.text.trim())
                appendLine()
            }
        }.trim()
    }

    fun onInputChange(text: String) {
        _inputText.value = text
    }

    fun onHistorySearchChange(query: String) {
        _historySearchQuery.value = query
    }

    fun startNewChat() {
        activeJob?.cancel()
        _streamState.value = ChatStreamState.Idle
        _activeModelLabel.value = null
        _activeConversationId.value = null
        _attachedBitmap.value = null
        _inputText.value = ""
    }

    fun selectConversation(id: Long) {
        activeJob?.cancel()
        _streamState.value = ChatStreamState.Idle
        _activeModelLabel.value = null
        _activeConversationId.value = id
        _attachedBitmap.value = null
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            localRepo.deleteConversation(id)
            if (_activeConversationId.value == id) {
                startNewChat()
            }
        }
    }

    fun attachImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val bitmap = MediaHelper.decodeSampledBitmap(getApplication(), uri, maxDim = 1024)
            _attachedBitmap.value = bitmap
        }
    }

    fun clearAttachedImage() {
        _attachedBitmap.value = null
    }

    fun stopGeneration() {
        activeJob?.cancel()
        val current = _streamState.value
        val conversationId = _activeConversationId.value
        _streamState.value = ChatStreamState.Idle
        if (current is ChatStreamState.Streaming && current.partialText.isNotBlank() && conversationId != null) {
            viewModelScope.launch {
                localRepo.addMessage(conversationId, role = "model", text = current.partialText)
            }
        }
    }

    fun sendMessage(overridePrompt: String? = null) {
        val rawPrompt = (overridePrompt ?: _inputText.value).trim()
        val bitmapToSend = _attachedBitmap.value
        if (rawPrompt.isEmpty() && bitmapToSend == null) return
        if (_streamState.value !is ChatStreamState.Idle) return

        val finalPrompt = rawPrompt.ifEmpty { "صف وحلل هذه الصورة بالتفصيل." }
        _inputText.value = ""
        _attachedBitmap.value = null

        activeJob = viewModelScope.launch {
            val settings: UserSettings = settingsRepo.settings.first()
            val convId = _activeConversationId.value ?: run {
                val newId = localRepo.createConversation(finalPrompt.take(48))
                _activeConversationId.value = newId
                newId
            }

            // Build prior history BEFORE inserting current user message
            val priorMessages = localRepo.getMessagesOnce(convId)
                .filter { !it.isError && it.text.isNotBlank() }
                .takeLast(16)
            val historyPairs = priorMessages.map { msg ->
                val role = if (msg.role == "user") "user" else "assistant"
                role to msg.text
            }

            // Persist attached image locally if present
            val savedImagePath = bitmapToSend?.let { bmp ->
                runCatching { MediaHelper.saveBitmapInternally(getApplication(), bmp, "chat_img") }.getOrNull()
            }

            localRepo.addMessage(
                conversationId = convId,
                role = "user",
                text = finalPrompt,
                imagePath = savedImagePath
            )

            _activeModelLabel.value = settings.modelIdFor(settings.provider)
            _streamState.value = ChatStreamState.WaitingFirstToken
            try {
                val fullReply = aiRepo.streamChatTurn(
                    settings = settings,
                    historyPairs = historyPairs,
                    userPrompt = finalPrompt,
                    attachedImage = bitmapToSend,
                    onModelUsed = { usedModel ->
                        _activeModelLabel.value = usedModel
                    },
                    onDelta = { partial ->
                        _streamState.value = ChatStreamState.Streaming(partial)
                    }
                )
                _streamState.value = ChatStreamState.Idle
                if (fullReply.isNotBlank()) {
                    localRepo.addMessage(convId, role = "model", text = fullReply)
                } else {
                    localRepo.addMessage(
                        convId,
                        role = "model",
                        text = "لم يُرجع النموذج نصاً. يرجى المحاولة بصياغة أخرى.",
                        isError = true
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat request timed out", e)
                _streamState.value = ChatStreamState.Idle
                localRepo.addMessage(
                    convId,
                    role = "model",
                    text = "انتهت مهلة الاتصال بالنموذج. تحقق من الشبكة وحاول مرة أخرى.",
                    isError = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _streamState.value = ChatStreamState.Idle
                val reason = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "خطأ غير معروف في الاتصال بالنموذج."
                localRepo.addMessage(
                    convId,
                    role = "model",
                    text = "تعذر إتمام الطلب: $reason",
                    isError = true
                )
            }
        }
    }
}
