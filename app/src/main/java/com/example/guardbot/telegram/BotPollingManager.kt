package com.example.guardbot.telegram

import com.example.guardbot.data.BotPrefsStore
import com.example.guardbot.data.GuardRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class EngineStatus(val labelAr: String) {
    STOPPED("متوقف"),
    CONNECTING("جاري الاتصال..."),
    RUNNING("متصل ويعمل"),
    ERROR("خطأ في الاتصال")
}

data class EngineTelemetry(
    val status: EngineStatus = EngineStatus.STOPPED,
    val lastError: String? = null,
    val updatesReceived: Long = 0L,
    val startedAtMs: Long = 0L,
    val lastPingMs: Long = 0L,
    val botUsername: String = "",
    val botFirstName: String = ""
)

class BotPollingManager(
    val api: TelegramApiClient,
    val engine: ProtectionEngine,
    private val repository: GuardRepository,
    private val prefsStore: BotPrefsStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null

    private val _telemetry = MutableStateFlow(EngineTelemetry())
    val telemetry: StateFlow<EngineTelemetry> = _telemetry.asStateFlow()

    val isRunning: Boolean
        get() = pollingJob?.isActive == true

    fun start() {
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            val prefs = prefsStore.getSnapshot()
            if (prefs.botToken.isBlank() || prefs.ownerId == 0L) {
                _telemetry.value = EngineTelemetry(
                    status = EngineStatus.ERROR,
                    lastError = "يرجى إدخال توكن البوت وآيدي المالك أولاً"
                )
                return@launch
            }

            _telemetry.value = EngineTelemetry(
                status = EngineStatus.CONNECTING,
                botUsername = prefs.botUsername,
                botFirstName = prefs.botFirstName
            )

            // Verify token & clear webhook so long-polling works cleanly
            val t0 = System.currentTimeMillis()
            val meRes = api.getMe(prefs.botToken)
            val ping = System.currentTimeMillis() - t0
            if (meRes !is ApiResult.Success) {
                val err = (meRes as ApiResult.Error).message
                _telemetry.value = EngineTelemetry(status = EngineStatus.ERROR, lastError = err)
                repository.log(0L, "النظام", "ERROR", "فشل التحقق من التوكن: $err")
                prefsStore.setRunning(false)
                return@launch
            }

            val botInfo = meRes.data
            prefsStore.saveBotSetup(prefs.botToken, prefs.ownerId, botInfo.id, botInfo.username, botInfo.firstName)
            prefsStore.setRunning(true)
            api.deleteWebhook(prefs.botToken)
            registerBotCommands(prefs.botToken)

            var offset = prefs.lastUpdateOffset
            var updatesCount = 0L
            var backoffMs = 1500L
            val startedAt = System.currentTimeMillis()

            _telemetry.value = EngineTelemetry(
                status = EngineStatus.RUNNING,
                startedAtMs = startedAt,
                lastPingMs = ping,
                botUsername = botInfo.username,
                botFirstName = botInfo.firstName
            )
            repository.log(0L, "النظام", "SYSTEM", "تم تشغيل البوت @${botInfo.username} بنجاح (Ping: ${ping}ms)")

            try {
                while (isActive) {
                    val startCall = System.currentTimeMillis()
                    val res = api.getUpdates(prefs.botToken, offset, timeoutSeconds = 25)
                    val callMs = System.currentTimeMillis() - startCall

                    when (res) {
                        is ApiResult.Success -> {
                            backoffMs = 1500L
                            val arr = res.data
                            if (arr.length() > 0) {
                                for (i in 0 until arr.length()) {
                                    val upd = arr.optJSONObject(i) ?: continue
                                    val updId = upd.optLong("update_id")
                                    if (updId >= offset) {
                                        offset = updId + 1
                                    }
                                    updatesCount++
                                    engine.processUpdate(
                                        update = upd,
                                        token = prefs.botToken,
                                        ownerId = prefs.ownerId,
                                        botId = botInfo.id,
                                        botUsername = botInfo.username
                                    )
                                }
                                prefsStore.setOffset(offset)
                            }
                            _telemetry.value = _telemetry.value.copy(
                                status = EngineStatus.RUNNING,
                                lastError = null,
                                updatesReceived = updatesCount,
                                lastPingMs = if (callMs < 3000) callMs else ping
                            )
                        }

                        is ApiResult.Error -> {
                            if (res.errorCode == 401) {
                                _telemetry.value = _telemetry.value.copy(
                                    status = EngineStatus.ERROR,
                                    lastError = "توكن البوت غير صالح (401)"
                                )
                                repository.log(0L, "النظام", "ERROR", "تم إيقاف البوت: التوكن غير صالح")
                                break
                            }
                            val waitMs = if (res.retryAfterSeconds > 0) {
                                res.retryAfterSeconds * 1000L + 500L
                            } else {
                                backoffMs.also { backoffMs = (backoffMs * 2).coerceAtMost(12_000L) }
                            }
                            _telemetry.value = _telemetry.value.copy(
                                status = EngineStatus.ERROR,
                                lastError = "انقطع الاتصال مؤقتاً — إعادة المحاولة..."
                            )
                            delay(waitMs)
                        }
                    }
                }
            } catch (_: CancellationException) {
                // Clean stop
            } finally {
                prefsStore.setRunning(false)
                if (_telemetry.value.status != EngineStatus.ERROR) {
                    _telemetry.value = _telemetry.value.copy(status = EngineStatus.STOPPED)
                }
            }
        }
    }

    fun ensureAlive() {
        if (!isRunning) {
            scope.launch {
                val p = prefsStore.getSnapshot()
                if (p.isConfigured && !p.userStoppedExplicitly && p.botToken.isNotBlank()) {
                    start()
                }
            }
        }
    }

    fun stop() {
        pollingJob?.cancel()
        pollingJob = null
        scope.launch {
            prefsStore.setRunning(false)
            prefsStore.setUserStoppedExplicitly(true)
            repository.log(0L, "النظام", "SYSTEM", "تم إيقاف تشغيل البوت يدوياً")
        }
        _telemetry.value = _telemetry.value.copy(status = EngineStatus.STOPPED, lastError = null)
    }

    private suspend fun registerBotCommands(token: String) {
        api.setMyCommands(
            token,
            listOf(
                "start" to "تشغيل البوت والقائمة الرئيسية",
                "panel" to "فتح لوحة تحكم الحماية بالأزرار",
                "help" to "قائمة الأوامر والشرح التفصيلي",
                "rules" to "عرض قوانين المجموعة",
                "id" to "عرض معلومات العضو والآيدي"
            )
        )
    }
}
