package com.example.guardbot.factory

import android.content.Context
import android.os.SystemClock
import com.example.guardbot.data.BotPrefsStore
import com.example.guardbot.factory.data.BotType
import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryRepository
import com.example.guardbot.factory.engines.ChannelManagerEngine
import com.example.guardbot.factory.engines.ChildBotContext
import com.example.guardbot.factory.engines.ChildGuardEngine
import com.example.guardbot.factory.engines.ContestEngine
import com.example.guardbot.factory.engines.FeedbackEngine
import com.example.guardbot.factory.engines.ForceBroadcastEngine
import com.example.guardbot.factory.engines.GamesEngine
import com.example.guardbot.factory.engines.MenuBuilderEngine
import com.example.guardbot.factory.engines.ReferralEngine
import com.example.guardbot.factory.engines.SaverEngine
import com.example.guardbot.factory.engines.StoreEngine
import com.example.guardbot.telegram.ApiResult
import com.example.guardbot.telegram.EngineStatus
import com.example.guardbot.telegram.TelegramApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class ChildRuntimeState(
    val botId: Long,
    val status: EngineStatus = EngineStatus.STOPPED,
    val pingMs: Long = 0L,
    val lastError: String? = null
)

data class FactoryTelemetry(
    val masterStatus: EngineStatus = EngineStatus.STOPPED,
    val masterUsername: String = "",
    val masterPingMs: Long = 0L,
    val masterError: String? = null,
    val activeChildCount: Int = 0,
    val totalChildCount: Int = 0,
    val childStates: Map<Long, ChildRuntimeState> = emptyMap()
)

/**
 * Isolated multi-tenant supervisor hosting the Master Factory Bot and all spawned child bots
 * concurrently on HTTP/1.1 long-polling inside one persistent 24/7 Foreground Service.
 */
class BotSupervisorManager(
    private val context: Context,
    private val api: TelegramApiClient,
    private val repo: FactoryRepository,
    private val prefsStore: BotPrefsStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var masterJob: Job? = null
    private val childJobs = ConcurrentHashMap<Long, Job>()
    @Volatile
    private var runningRequested = false

    // Shared stateless/thread-safe engine instances
    private val guardEngine = ChildGuardEngine()
    private val feedbackEngine = FeedbackEngine()
    private val menuEngine = MenuBuilderEngine()
    private val channelEngine = ChannelManagerEngine()
    private val forceBcEngine = ForceBroadcastEngine()
    private val referralEngine = ReferralEngine()
    private val contestEngine = ContestEngine()
    private val storeEngine = StoreEngine()
    private val gamesEngine = GamesEngine()
    private val saverEngine = SaverEngine()

    private val masterHandler = MasterFactoryHandler(
        context = context,
        api = api,
        repo = repo,
        prefsStore = prefsStore,
        onChildBotChanged = { bot ->
            if (bot.isEnabled) restartChildBot(bot) else stopChildBot(bot.botId)
        },
        onChildBotDeleted = { botId -> stopChildBot(botId) }
    )

    private val _telemetry = MutableStateFlow(FactoryTelemetry())
    val telemetry: StateFlow<FactoryTelemetry> = _telemetry.asStateFlow()

    fun startAll() {
        runningRequested = true
        scope.launch {
            startMasterIfConfigured()
            val bots = repo.getAllBotsOnce()
            refreshCounts(bots.size)
            bots.filter { it.isEnabled }.forEach { startChildBot(it) }
        }
    }

    fun stopAll() {
        runningRequested = false
        masterJob?.cancel()
        masterJob = null
        childJobs.values.forEach { it.cancel() }
        childJobs.clear()
        _telemetry.update {
            it.copy(
                masterStatus = EngineStatus.STOPPED,
                activeChildCount = 0,
                childStates = it.childStates.mapValues { (_, s) -> s.copy(status = EngineStatus.STOPPED) }
            )
        }
    }

    fun ensureAllAlive() {
        if (!runningRequested) return
        scope.launch {
            val prefs = prefsStore.getSnapshot()
            if (prefs.factoryMasterToken.isNotBlank() && masterJob?.isActive != true) {
                startMasterIfConfigured()
            }
            val bots = repo.getAllBotsOnce()
            refreshCounts(bots.size)
            bots.filter { it.isEnabled }.forEach { bot ->
                if (childJobs[bot.botId]?.isActive != true) {
                    startChildBot(bot)
                }
            }
        }
    }

    fun restartMaster() {
        masterJob?.cancel()
        masterJob = null
        scope.launch { startMasterIfConfigured() }
    }

    fun stopMaster() {
        masterJob?.cancel()
        masterJob = null
        _telemetry.update { it.copy(masterStatus = EngineStatus.STOPPED, masterError = null) }
    }

    private suspend fun startMasterIfConfigured() {
        val prefs = prefsStore.getSnapshot()
        val token = prefs.factoryMasterToken.trim()
        if (token.isBlank()) {
            _telemetry.update { it.copy(masterStatus = EngineStatus.STOPPED, masterUsername = "") }
            return
        }
        if (masterJob?.isActive == true) return
        _telemetry.update { it.copy(masterStatus = EngineStatus.CONNECTING, masterUsername = prefs.factoryMasterUsername, masterError = null) }
        masterJob = scope.launch {
            runCatching { api.deleteWebhook(token) }
            runCatching {
                api.setMyCommands(
                    token,
                    listOf(
                        "start" to "فتح مصنع البوتات الشامل",
                        "cancel" to "إلغاء العملية الحالية"
                    )
                )
            }
            var offset = prefs.factoryMasterOffset
            var backoff = 1500L
            while (isActive) {
                val snap = prefsStore.getSnapshot()
                if (snap.factoryMasterToken.trim() != token) break
                val t0 = SystemClock.elapsedRealtime()
                val res = api.getUpdates(token, offset, timeoutSeconds = 20)
                val ping = SystemClock.elapsedRealtime() - t0
                when (res) {
                    is ApiResult.Success -> {
                        backoff = 1500L
                        _telemetry.update {
                            it.copy(masterStatus = EngineStatus.RUNNING, masterUsername = snap.factoryMasterUsername, masterPingMs = ping, masterError = null)
                        }
                        val arr = res.data
                        for (i in 0 until arr.length()) {
                            val u = arr.optJSONObject(i) ?: continue
                            val uid = u.optLong("update_id")
                            if (uid >= offset) {
                                offset = uid + 1
                                prefsStore.setFactoryOffset(offset)
                            }
                            try {
                                masterHandler.handleUpdate(u, snap)
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (e: Exception) {
                                repo.log(0L, "المصنع الرئيسي", "ERROR", "خطأ في معالجة تحديث: ${e.message}")
                            }
                        }
                    }
                    is ApiResult.Error -> {
                        val err = humanizeError(res.errorCode, res.message)
                        if (res.errorCode == 401) {
                            _telemetry.update { it.copy(masterStatus = EngineStatus.ERROR, masterError = err) }
                            break
                        }
                        _telemetry.update { it.copy(masterStatus = EngineStatus.RECONNECTING, masterError = err) }
                        val wait = if (res.retryAfterSeconds > 0) res.retryAfterSeconds * 1000L else backoff
                        delay(wait)
                        backoff = (backoff * 2).coerceAtMost(20_000L)
                    }
                }
            }
        }
    }

    fun startChildBot(bot: FactoryBotEntity) {
        if (!bot.isEnabled || childJobs[bot.botId]?.isActive == true) return
        updateChildState(bot.botId, EngineStatus.CONNECTING, 0L, null)
        val job = scope.launch {
            runCatching { api.deleteWebhook(bot.token) }
            var offset = bot.lastOffset
            var backoff = 2000L
            while (isActive) {
                val latest = repo.getBot(bot.botId) ?: break
                if (!latest.isEnabled) break
                val t0 = SystemClock.elapsedRealtime()
                val res = api.getUpdates(latest.token, offset, timeoutSeconds = 20)
                val ping = SystemClock.elapsedRealtime() - t0
                when (res) {
                    is ApiResult.Success -> {
                        backoff = 2000L
                        updateChildState(latest.botId, EngineStatus.RUNNING, ping, null)
                        if (latest.lastError != null) repo.setBotError(latest.botId, null)
                        val primaryOwnerId = prefsStore.getSnapshot().ownerId
                        val ctx = ChildBotContext(context, api, repo, primaryOwnerId)
                        val arr = res.data
                        for (i in 0 until arr.length()) {
                            val u = arr.optJSONObject(i) ?: continue
                            val uid = u.optLong("update_id")
                            if (uid >= offset) {
                                offset = uid + 1
                                repo.setBotOffset(latest.botId, offset)
                            }
                            repo.incrementBotMessages(latest.botId)
                            try {
                                dispatchToEngine(latest.parsedType, u, latest, ctx)
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (e: Exception) {
                                repo.log(latest.botId, latest.firstName, "ERROR", "خطأ: ${e.message}")
                            }
                        }
                    }
                    is ApiResult.Error -> {
                        val err = humanizeError(res.errorCode, res.message)
                        if (res.errorCode == 401) {
                            repo.setBotEnabled(latest.botId, false)
                            repo.setBotError(latest.botId, err)
                            repo.log(latest.botId, latest.firstName, "ERROR", "توقف البوت تلقائياً: $err")
                            updateChildState(latest.botId, EngineStatus.ERROR, ping, err)
                            break
                        }
                        repo.setBotError(latest.botId, err)
                        updateChildState(latest.botId, EngineStatus.RECONNECTING, ping, err)
                        val wait = if (res.retryAfterSeconds > 0) res.retryAfterSeconds * 1000L else backoff
                        delay(wait)
                        backoff = (backoff * 2).coerceAtMost(25_000L)
                    }
                }
            }
            childJobs.remove(bot.botId)
            recalcActive()
        }
        childJobs[bot.botId] = job
        recalcActive()
    }

    fun restartChildBot(bot: FactoryBotEntity) {
        stopChildBot(bot.botId)
        startChildBot(bot)
    }

    fun stopChildBot(botId: Long) {
        childJobs.remove(botId)?.cancel()
        updateChildState(botId, EngineStatus.STOPPED, 0L, null)
        recalcActive()
    }

    private suspend fun dispatchToEngine(
        type: BotType,
        update: org.json.JSONObject,
        bot: FactoryBotEntity,
        ctx: ChildBotContext
    ) {
        when (type) {
            BotType.GUARD -> guardEngine.handleUpdate(update, bot, ctx)
            BotType.FEEDBACK -> feedbackEngine.handleUpdate(update, bot, ctx)
            BotType.MENU_BUILDER -> menuEngine.handleUpdate(update, bot, ctx)
            BotType.CHANNEL_MANAGER -> channelEngine.handleUpdate(update, bot, ctx)
            BotType.FORCE_BROADCAST -> forceBcEngine.handleUpdate(update, bot, ctx)
            BotType.REFERRAL -> referralEngine.handleUpdate(update, bot, ctx)
            BotType.CONTEST -> contestEngine.handleUpdate(update, bot, ctx)
            BotType.STORE -> storeEngine.handleUpdate(update, bot, ctx)
            BotType.GAMES -> gamesEngine.handleUpdate(update, bot, ctx)
            BotType.SAVER -> saverEngine.handleUpdate(update, bot, ctx)
        }
    }

    private fun updateChildState(botId: Long, status: EngineStatus, pingMs: Long, err: String?) {
        _telemetry.update { t ->
            val next = t.childStates.toMutableMap()
            next[botId] = ChildRuntimeState(botId, status, pingMs, err)
            t.copy(
                childStates = next,
                activeChildCount = next.values.count { it.status == EngineStatus.RUNNING || it.status == EngineStatus.CONNECTING || it.status == EngineStatus.RECONNECTING }
            )
        }
    }

    private fun recalcActive() {
        _telemetry.update { t ->
            t.copy(activeChildCount = childJobs.values.count { it.isActive })
        }
    }

    private fun refreshCounts(total: Int) {
        _telemetry.update { it.copy(totalChildCount = total) }
    }

    private fun humanizeError(code: Int, raw: String): String = when {
        code == 401 -> "التوكن غير صالح أو ملغي من BotFather (401)"
        code == 409 -> "تعارض اتصال (409): البوت يعمل في جلسة أخرى"
        raw.contains("timeout", ignoreCase = true) -> "انقطاع مؤقت — إعادة المحاولة تلقائياً..."
        raw.contains("unable to resolve host", ignoreCase = true) -> "لا يوجد اتصال بالإنترنت — بانتظار الشبكة..."
        else -> raw.take(120)
    }
}
