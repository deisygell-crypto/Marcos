package com.example.guardbot.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GuardBotApplication
import com.example.guardbot.data.BannedWordEntity
import com.example.guardbot.data.BotPreferences
import com.example.guardbot.data.BotRole
import com.example.guardbot.data.CustomReplyEntity
import com.example.guardbot.data.GlobalDevEntity
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.data.GroupMemberRoleEntity
import com.example.guardbot.data.ModerationLogEntity
import com.example.guardbot.data.UserWarningEntity
import com.example.guardbot.service.GuardBotService
import com.example.guardbot.telegram.ApiResult
import com.example.guardbot.telegram.EngineTelemetry
import com.example.guardbot.telegram.TelegramKeyboardBuilder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GuardViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GuardBotApplication
    private val repository = app.repository
    private val prefsStore = app.prefsStore
    private val api = app.apiClient
    private val engine = app.protectionEngine
    private val polling = app.pollingManager

    val prefs: StateFlow<BotPreferences> = prefsStore.prefsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), BotPreferences()
    )

    val telemetry: StateFlow<EngineTelemetry> = polling.telemetry

    val groups: StateFlow<List<GroupConfigEntity>> = repository.allGroups.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val logs: StateFlow<List<ModerationLogEntity>> = repository.recentLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val globalDevs: StateFlow<List<GlobalDevEntity>> = repository.globalDevs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _selectedGroupId = MutableStateFlow<Long?>(null)
    val selectedGroupId: StateFlow<Long?> = _selectedGroupId.asStateFlow()

    val selectedGroup: StateFlow<GroupConfigEntity?> = _selectedGroupId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeGroup(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedBannedWords: StateFlow<List<BannedWordEntity>> = _selectedGroupId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeBannedWords(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCustomReplies: StateFlow<List<CustomReplyEntity>> = _selectedGroupId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeCustomReplies(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedRoles: StateFlow<List<GroupMemberRoleEntity>> = _selectedGroupId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeRoles(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedWarnings: StateFlow<List<UserWarningEntity>> = _selectedGroupId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeWarnings(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedGroupLogs: StateFlow<List<ModerationLogEntity>> = _selectedGroupId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeLogsForGroup(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isVerifying = MutableStateFlow(false)
    val isVerifying: StateFlow<Boolean> = _isVerifying.asStateFlow()

    private val _setupError = MutableStateFlow<String?>(null)
    val setupError: StateFlow<String?> = _setupError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearSetupError() {
        _setupError.value = null
    }

    fun selectGroup(chatId: Long?) {
        _selectedGroupId.value = chatId
    }

    fun verifyAndStartBot(rawToken: String, rawOwnerId: String) {
        val token = rawToken.trim()
        val ownerId = rawOwnerId.trim().toLongOrNull()
        if (token.isEmpty() || !token.contains(":")) {
            _setupError.value = "يرجى إدخال توكن بوت صحيح من @BotFather"
            return
        }
        if (ownerId == null || ownerId <= 0L) {
            _setupError.value = "يرجى إدخال آيدي المالك الرقمي الصحيح"
            return
        }

        _isVerifying.value = true
        _setupError.value = null
        viewModelScope.launch {
            when (val res = api.getMe(token)) {
                is ApiResult.Success -> {
                    val bot = res.data
                    prefsStore.saveBotSetup(token, ownerId, bot.id, bot.username, bot.firstName)
                    repository.log(0L, "النظام", "SYSTEM", "تم ربط البوت @${bot.username} بنجاح")
                    GuardBotService.start(app)
                    _snackbarMessage.value = "تم تفعيل البوت @${bot.username} بنجاح!"
                }
                is ApiResult.Error -> {
                    _setupError.value = "فشل التحقق: ${res.message}"
                }
            }
            _isVerifying.value = false
        }
    }

    fun toggleBotService() {
        if (polling.isRunning) {
            GuardBotService.stop(app)
            _snackbarMessage.value = "تم إيقاف البوت مؤقتاً"
        } else {
            val current = prefs.value
            if (!current.isConfigured || current.botToken.isBlank()) {
                _snackbarMessage.value = "يرجى ضبط توكن البوت أولاً"
                return
            }
            GuardBotService.start(app)
            _snackbarMessage.value = "جاري تشغيل محرك الحماية..."
        }
    }

    fun disconnectAndResetCredentials() {
        GuardBotService.stop(app)
        viewModelScope.launch {
            prefsStore.clearBotCredentials()
            _snackbarMessage.value = "تم فصل البوت ومسح بيانات الاتصال"
        }
    }

    fun addGroupManually(identifier: String) {
        val clean = identifier.trim()
        if (clean.isEmpty()) {
            _snackbarMessage.value = "أدخل آيدي المجموعة (-100...) أو المعرف @username"
            return
        }
        viewModelScope.launch {
            val token = prefsStore.getSnapshot().botToken
            if (token.isBlank()) return@launch
            when (val res = api.getChat(token, clean)) {
                is ApiResult.Success -> {
                    val obj = res.data
                    val chatId = obj.optLong("id")
                    val title = obj.optString("title", "مجموعة $chatId")
                    val username = obj.optString("username", "")
                    val type = obj.optString("type", "supergroup")
                    if (type == "private") {
                        _snackbarMessage.value = "هذا معرف مستخدم وليس مجموعة أو قناة"
                        return@launch
                    }
                    val group = repository.getOrCreateGroup(chatId, title, username, type)
                    val countRes = api.getChatMemberCount(token, chatId)
                    val count = if (countRes is ApiResult.Success) countRes.data else group.memberCount
                    repository.saveGroup(group.copy(memberCount = count))
                    repository.log(chatId, title, "SYSTEM", "تمت إضافة المجموعة يدوياً مع عزل كامل")
                    _selectedGroupId.value = chatId
                    _snackbarMessage.value = "تمت إضافة «$title» بنجاح!"
                }
                is ApiResult.Error -> {
                    _snackbarMessage.value = "تعذر العثور على المجموعة: ${res.message}"
                }
            }
        }
    }

    fun updateGroup(group: GroupConfigEntity) {
        viewModelScope.launch {
            repository.saveGroup(group)
        }
    }

    fun toggleLockAllChatOnTelegram(group: GroupConfigEntity, locked: Boolean) {
        viewModelScope.launch {
            val updated = group.copy(lockAllChat = locked)
            repository.saveGroup(updated)
            val token = prefsStore.getSnapshot().botToken
            if (token.isNotBlank()) {
                api.setChatAllPermissions(token, group.chatId, canSend = !locked)
            }
            repository.log(group.chatId, group.title, "LOCK", if (locked) "قفل الدردشة من التطبيق" else "فتح الدردشة من التطبيق")
            _snackbarMessage.value = if (locked) "تم قفل الدردشة في المجموعة" else "تم فتح الدردشة"
        }
    }

    fun syncGroupFromTelegram(group: GroupConfigEntity) {
        viewModelScope.launch {
            val token = prefsStore.getSnapshot().botToken
            if (token.isBlank()) return@launch
            engine.invalidateAdminCache(group.chatId)
            val countRes = api.getChatMemberCount(token, group.chatId)
            if (countRes is ApiResult.Success) {
                repository.saveGroup(group.copy(memberCount = countRes.data))
                _snackbarMessage.value = "تم التحديث: ${countRes.data} عضو"
            } else {
                _snackbarMessage.value = "تعذر التحديث: ${(countRes as ApiResult.Error).message}"
            }
        }
    }

    fun sendControlPanelToGroup(group: GroupConfigEntity) {
        viewModelScope.launch {
            val token = prefsStore.getSnapshot().botToken
            if (token.isBlank()) return@launch
            val res = engine.sendBotPhotoMessage(
                token = token,
                chatId = group.chatId,
                caption = TelegramKeyboardBuilder.mainPanelText(group),
                keyboard = TelegramKeyboardBuilder.mainPanelKeyboard(group)
            )
            _snackbarMessage.value = if (res is ApiResult.Success) {
                "تم إرسال لوحة الأزرار مع الصورة إلى «${group.title}»"
            } else {
                "فشل الإرسال: ${(res as ApiResult.Error).message}"
            }
        }
    }

    fun sendWelcomePreviewToGroup(group: GroupConfigEntity) {
        viewModelScope.launch {
            val p = prefsStore.getSnapshot()
            if (p.botToken.isBlank()) return@launch
            engine.sendGroupWelcome(p.botToken, group, p.ownerId, p.botFirstName.ifBlank { "المالك" }, p.botUsername)
            _snackbarMessage.value = "تم إرسال معاينة الترحيب بالصورة إلى المجموعة!"
        }
    }

    fun sendBroadcastToAllGroups(message: String) {
        val text = message.trim()
        if (text.isEmpty()) return
        viewModelScope.launch {
            val token = prefsStore.getSnapshot().botToken
            if (token.isBlank()) return@launch
            val list = repository.getAllGroupsOnce()
            if (list.isEmpty()) {
                _snackbarMessage.value = "لا توجد مجموعات مضافة لإرسال الإذاعة"
                return@launch
            }
            var sent = 0
            list.forEach { g ->
                val res = api.sendMessage(
                    token,
                    g.chatId,
                    "<b>إعلان عام</b>\n━━━━━━━━━━━━━━━━\n${TelegramKeyboardBuilder.escapeHtml(text)}"
                )
                if (res is ApiResult.Success) sent++
            }
            repository.log(0L, "النظام", "SYSTEM", "تم إرسال إذاعة إلى $sent/${list.size} مجموعة")
            _snackbarMessage.value = "تم إرسال الإذاعة إلى $sent من أصل ${list.size} مجموعة"
        }
    }

    fun deleteGroupCompletely(chatId: Long) {
        viewModelScope.launch {
            repository.deleteGroupComplete(chatId)
            if (_selectedGroupId.value == chatId) _selectedGroupId.value = null
            _snackbarMessage.value = "تم حذف إعدادات المجموعة المعزولة"
        }
    }

    fun addBannedWord(chatId: Long, word: String, action: String) {
        viewModelScope.launch {
            repository.addBannedWord(chatId, word, action)
            _snackbarMessage.value = "تم منع الكلمة في هذه المجموعة فقط"
        }
    }

    fun removeBannedWord(id: Long) {
        viewModelScope.launch { repository.removeBannedWordById(id) }
    }

    fun addCustomReply(chatId: Long, trigger: String, response: String, matchExact: Boolean) {
        viewModelScope.launch {
            repository.addCustomReply(chatId, trigger, response, matchExact)
            _snackbarMessage.value = "تم حفظ الرد المخصص لهذه المجموعة فقط"
        }
    }

    fun removeCustomReply(id: Long) {
        viewModelScope.launch { repository.removeCustomReplyById(id) }
    }

    fun setMemberRole(chatId: Long, userId: Long, userName: String, role: BotRole) {
        viewModelScope.launch {
            repository.setRole(chatId, userId, userName, "", role)
            _snackbarMessage.value = "تم تحديث الرتبة إلى ${role.labelAr}"
        }
    }

    fun clearUserWarning(chatId: Long, userId: Long) {
        viewModelScope.launch {
            repository.clearWarnings(chatId, userId)
            _snackbarMessage.value = "تم تصفير تحذيرات العضو"
        }
    }

    fun addGlobalDev(userIdStr: String, name: String) {
        val id = userIdStr.trim().toLongOrNull() ?: return
        viewModelScope.launch {
            repository.addGlobalDev(id, name.trim().ifBlank { "مطور $id" })
            _snackbarMessage.value = "تمت إضافة المطور العام"
        }
    }

    fun removeGlobalDev(userId: Long) {
        viewModelScope.launch { repository.removeGlobalDev(userId) }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
            _snackbarMessage.value = "تم تنظيف سجل العمليات"
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { prefsStore.setDarkTheme(dark) }
    }

    fun setAutoStartOnBoot(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setAutoStartOnBoot(enabled) }
    }

    private val _forceSubTestResult = MutableStateFlow<Pair<Boolean, String>?>(null)
    val forceSubTestResult: StateFlow<Pair<Boolean, String>?> = _forceSubTestResult.asStateFlow()

    private val _isTestingForceSub = MutableStateFlow(false)
    val isTestingForceSub: StateFlow<Boolean> = _isTestingForceSub.asStateFlow()

    fun setDefaultChannelUrl(url: String) {
        viewModelScope.launch {
            prefsStore.setDefaultChannelUrl(url)
            _snackbarMessage.value = "تم حفظ رابط قناة التحديثات"
        }
    }

    fun saveGlobalForceSub(enabled: Boolean, channelInput: String, inviteUrl: String) {
        viewModelScope.launch {
            val cleanCh = channelInput.trim()
            if (enabled && cleanCh.isEmpty()) {
                _snackbarMessage.value = "أدخل رابط القناة أو معرفها (@channel) أولاً"
                return@launch
            }
            prefsStore.saveGlobalForceSub(enabled, cleanCh, inviteUrl.trim())
            engine.invalidateAllForceSubCaches()
            _snackbarMessage.value = if (enabled) {
                "تم تفعيل الاشتراك الإجباري لتشغيل البوت"
            } else {
                "تم تعطيل الاشتراك الإجباري"
            }
        }
    }

    fun testGlobalForceSubChannel(channelInput: String, inviteUrl: String) {
        val parsed = com.example.guardbot.telegram.ChannelParser.parse(channelInput, inviteUrl)
        if (parsed.apiChatId.isBlank()) {
            _forceSubTestResult.value = false to "أدخل معرف قناة عام (@channel) أو آيدي رقمي (-100...) للتحقق عبر تلجرام"
            return
        }
        _isTestingForceSub.value = true
        _forceSubTestResult.value = null
        viewModelScope.launch {
            val snap = prefsStore.getSnapshot()
            if (snap.botToken.isBlank() || snap.botId == 0L) {
                _forceSubTestResult.value = false to "البوت غير متصل حالياً"
                _isTestingForceSub.value = false
                return@launch
            }
            when (val res = api.getChatMemberStatus(snap.botToken, parsed.apiChatId, snap.botId)) {
                is ApiResult.Success -> {
                    val status = res.data
                    if (status == "administrator" || status == "creator") {
                        _forceSubTestResult.value = true to "ممتاز! البوت مشرف في ${parsed.displayLabel} ويمكنه التحقق من اشتراك الجميع."
                    } else {
                        _forceSubTestResult.value = false to "يجب رفع البوت مشرفاً في القناة ${parsed.displayLabel} حتى يستطيع التحقق من الاشتراكات."
                    }
                }
                is ApiResult.Error -> {
                    _forceSubTestResult.value = false to "تعذر فحص القناة: ${res.message}"
                }
            }
            _isTestingForceSub.value = false
        }
    }
}
