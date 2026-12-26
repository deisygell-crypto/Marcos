package com.example.guardbot.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GuardBotApplication
import com.example.guardbot.data.BotPreferences
import com.example.guardbot.factory.FactoryTelemetry
import com.example.guardbot.factory.data.BotType
import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryItemEntity
import com.example.guardbot.factory.data.FactoryLogEntity
import com.example.guardbot.service.GuardBotService
import com.example.guardbot.telegram.ApiResult
import com.example.guardbot.telegram.ChannelParser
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
class FactoryViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GuardBotApplication
    private val repo = app.factoryRepository
    private val prefsStore = app.prefsStore
    private val api = app.apiClient
    private val supervisor = app.factorySupervisor

    val prefs: StateFlow<BotPreferences> = prefsStore.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BotPreferences())

    val telemetry: StateFlow<FactoryTelemetry> = supervisor.telemetry

    val allBots: StateFlow<List<FactoryBotEntity>> = repo.allBots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLogs: StateFlow<List<FactoryLogEntity>> = repo.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedBotId = MutableStateFlow<Long?>(null)

    val selectedBot: StateFlow<FactoryBotEntity?> = _selectedBotId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.observeBot(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedBotLogs: StateFlow<List<FactoryLogEntity>> = _selectedBotId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeLogsForBot(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedBotProducts: StateFlow<List<FactoryItemEntity>> = _selectedBotId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeItems(id, "PRODUCT") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedBotButtons: StateFlow<List<FactoryItemEntity>> = _selectedBotId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeItems(id, "BUTTON") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedBotBanned: StateFlow<List<FactoryItemEntity>> = _selectedBotId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeItems(id, "BANNED") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedBotReplies: StateFlow<List<FactoryItemEntity>> = _selectedBotId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeItems(id, "REPLY") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedBotNotes: StateFlow<List<FactoryItemEntity>> = _selectedBotId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeItems(id, "NOTE") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbar = MutableStateFlow<String?>(null)
    val snackbar: StateFlow<String?> = _snackbar.asStateFlow()

    fun consumeSnackbar() { _snackbar.value = null }
    fun selectBot(botId: Long?) { _selectedBotId.value = botId }

    fun saveAndStartMasterFactory(rawToken: String) {
        val token = rawToken.trim()
        if (!token.contains(":") || token.length < 30) {
            _snackbar.value = "صيغة توكن بوت المصنع غير صحيحة"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val snap = prefsStore.getSnapshot()
            val meRes = api.getMe(token)
            when (meRes) {
                is ApiResult.Error -> _snackbar.value = "فشل التحقق من التوكن: ${meRes.message}"
                is ApiResult.Success -> {
                    val me = meRes.data
                    if (me.id == snap.botId && snap.botId != 0L) {
                        _snackbar.value = "لا يمكن استخدام نفس توكن البوت الأساسي للمصنع"
                    } else {
                        prefsStore.saveFactoryMaster(token, me.id, me.username, me.firstName)
                        GuardBotService.start(app)
                        supervisor.restartMaster()
                        repo.log(0L, "المصنع الرئيسي", "INFO", "تم تفعيل بوت المصنع الرئيسي @${me.username}")
                        _snackbar.value = "✅ تم تشغيل مصنع البوتات الرئيسي @${me.username} بنجاح!"
                    }
                }
            }
            _isBusy.value = false
        }
    }

    fun startAllHost() {
        viewModelScope.launch {
            prefsStore.setUserStoppedExplicitly(false)
            GuardBotService.start(app)
            supervisor.startAll()
            _snackbar.value = "🚀 تم تشغيل الاستضافة الدائمة 24/7 لجميع البوتات"
        }
    }

    fun stopMasterFactory() {
        supervisor.stopMaster()
        _snackbar.value = "⏸ تم إيقاف بوت المصنع الرئيسي"
    }

    fun clearMasterFactory() {
        viewModelScope.launch {
            supervisor.stopMaster()
            prefsStore.clearFactoryMaster()
            _snackbar.value = "تم فصل بوت المصنع الرئيسي"
        }
    }

    fun setFactoryMaintenance(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setFactoryEnabled(enabled)
            _snackbar.value = if (enabled) "🟢 المصنع مفتوح للمستخدمين" else "🛠 تم تفعيل وضع الصيانة"
        }
    }

    fun setFactoryPublicMode(publicMode: Boolean) {
        viewModelScope.launch {
            prefsStore.setFactoryPublicMode(publicMode)
            _snackbar.value = if (publicMode) "🌍 الصنع متاح للجميع" else "🔒 الصنع للمطور فقط"
        }
    }

    fun setFactoryQuota(max: Int) {
        viewModelScope.launch {
            prefsStore.setFactoryMaxBotsPerUser(max)
            _snackbar.value = "الحد الأقصى لكل مستخدم: $max بوتات"
        }
    }

    fun saveFactoryForceSub(enabled: Boolean, rawChannel: String, rawUrl: String) {
        viewModelScope.launch {
            val parsed = ChannelParser.parse(rawChannel, rawUrl)
            prefsStore.saveFactoryForceSub(enabled, parsed.apiChatId, parsed.buttonUrl)
            _snackbar.value = if (enabled) "✅ تم تفعيل قناة الاشتراك الإجباري للمصنع" else "تم حفظ إعدادات قناة المصنع"
        }
    }

    fun createChildBotFromApp(rawToken: String, type: BotType, onSuccess: () -> Unit) {
        val token = rawToken.trim()
        if (!token.contains(":") || token.length < 30) {
            _snackbar.value = "أدخل توكن بوت صحيح من @BotFather"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val snap = prefsStore.getSnapshot()
            val meRes = api.getMe(token)
            when (meRes) {
                is ApiResult.Error -> _snackbar.value = "التوكن غير صالح: ${meRes.message}"
                is ApiResult.Success -> {
                    val me = meRes.data
                    if (me.id == snap.botId || me.id == snap.factoryMasterBotId) {
                        _snackbar.value = "هذا التوكن مستخدم مسبقاً للبوت الأساسي أو المصنع"
                    } else {
                        api.deleteWebhook(token)
                        val entity = FactoryBotEntity(
                            botId = me.id,
                            ownerUserId = snap.ownerId,
                            ownerName = "المطور",
                            token = token,
                            username = me.username,
                            firstName = me.firstName,
                            botType = type.code,
                            isEnabled = true
                        )
                        repo.saveBot(entity)
                        repo.log(me.id, me.firstName, "INFO", "إنشاء بوت ${type.shortTitleAr} (@${me.username}) من التطبيق")
                        GuardBotService.start(app)
                        supervisor.startChildBot(entity)
                        _snackbar.value = "🎉 تم إنشاء وتشغيل @${me.username} بنجاح!"
                        onSuccess()
                    }
                }
            }
            _isBusy.value = false
        }
    }

    fun toggleChildBot(bot: FactoryBotEntity) {
        viewModelScope.launch {
            val next = !bot.isEnabled
            val updated = bot.copy(isEnabled = next, lastError = null)
            repo.saveBot(updated)
            if (next) {
                GuardBotService.start(app)
                supervisor.restartChildBot(updated)
                _snackbar.value = "🟢 تم تشغيل @${bot.username}"
            } else {
                supervisor.stopChildBot(bot.botId)
                _snackbar.value = "🔴 تم إيقاف @${bot.username}"
            }
        }
    }

    fun restartChildBot(bot: FactoryBotEntity) {
        viewModelScope.launch {
            val updated = bot.copy(isEnabled = true, lastError = null)
            repo.saveBot(updated)
            GuardBotService.start(app)
            supervisor.restartChildBot(updated)
            _snackbar.value = "🔄 تمت إعادة تشغيل @${bot.username}"
        }
    }

    fun updateChildBot(bot: FactoryBotEntity) {
        viewModelScope.launch {
            repo.saveBot(bot)
            _snackbar.value = "✅ تم حفظ إعدادات @${bot.username}"
        }
    }

    fun deleteChildBot(bot: FactoryBotEntity) {
        viewModelScope.launch {
            supervisor.stopChildBot(bot.botId)
            repo.deleteBotCompletely(bot.botId)
            if (_selectedBotId.value == bot.botId) _selectedBotId.value = null
            _snackbar.value = "🗑 تم حذف البوت @${bot.username} بالكامل"
        }
    }

    fun addItem(botId: Long, kind: String, keyText: String, title: String = keyText, body: String = "", extra: String = "", price: String = "") {
        viewModelScope.launch {
            if (keyText.isBlank()) return@launch
            repo.addItem(
                FactoryItemEntity(
                    botId = botId,
                    kind = kind,
                    keyText = keyText.trim(),
                    title = title.trim(),
                    body = body.trim(),
                    extra = extra.trim(),
                    price = price.trim()
                )
            )
            _snackbar.value = "✅ تمت الإضافة بنجاح"
        }
    }

    fun deleteItem(itemId: Long) {
        viewModelScope.launch {
            repo.deleteItemById(itemId)
            _snackbar.value = "🗑 تم الحذف"
        }
    }
}
