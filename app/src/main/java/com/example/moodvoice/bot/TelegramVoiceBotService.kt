package com.example.moodvoice.bot

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.MoodVoiceApp
import com.example.R
import com.example.moodvoice.data.InlineButton
import com.example.moodvoice.data.StoredVoiceSettings
import com.example.moodvoice.data.TelegramIncoming
import com.example.moodvoice.model.ArabicVoiceCatalog
import com.example.moodvoice.model.BotRunState
import com.example.moodvoice.model.CustomAudioClip
import com.example.moodvoice.model.CustomVoicePack
import com.example.moodvoice.model.SynthesizedAudio
import com.example.moodvoice.model.VoicePersona
import com.example.moodvoice.model.VoiceSample
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class TelegramVoiceBotService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var activeToken: String = ""
    private var activeUsername: String = ""
    private val pendingTexts = ConcurrentHashMap<Long, Pair<Long, String>>() // chatId -> (replyMsgId, text)

    private val app by lazy { application as MoodVoiceApp }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopBotCleanly("تم إيقاف البوت يدوياً من الإشعار أو التطبيق.")
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                // Handle both explicit start and Android START_STICKY restart (intent == null)
                val passedToken = intent?.getStringExtra(EXTRA_BOT_TOKEN).orEmpty().trim()
                startForegroundSafe("جاري الاتصال ببوت تليجرام...")
                if (pollingJob?.isActive == true && (passedToken.isEmpty() || passedToken == activeToken) && activeToken.isNotBlank()) {
                    return START_STICKY
                }
                pollingJob?.cancel()
                pollingJob = serviceScope.launch {
                    val token = passedToken.ifBlank { app.prefsStore.getSnapshot().botToken.trim() }
                    if (token.isBlank()) {
                        failBot("لم يتم إدخال توكن البوت.")
                        stopSelf()
                        return@launch
                    }
                    runBotLoop(token)
                }
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        pollingJob?.cancel()
        releaseWakeLock()
        if (app.runtimeBus.state.value.runState == BotRunState.RUNNING ||
            app.runtimeBus.state.value.runState == BotRunState.STARTING
        ) {
            app.runtimeBus.setState(BotRunState.STOPPED)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun runBotLoop(token: String) {
        activeToken = token
        app.runtimeBus.resetSessionCounters()
        app.runtimeBus.setState(BotRunState.STARTING)
        app.runtimeBus.log("جاري التحقق من توكن بوت تليجرام...")

        val botInfo = app.telegramClient.getMe(token).getOrElse { err ->
            failBot("فشل التحقق من التوكن: ${err.message}")
            stopSelf()
            return
        }

        activeUsername = botInfo.username
        app.prefsStore.saveBotToken(token, botInfo.username)
        app.runtimeBus.setState(BotRunState.RUNNING, username = botInfo.username)
        app.runtimeBus.log("البوت يعمل الآن بنجاح: @${botInfo.username}")
        acquireWakeLock()
        updateNotification("يعمل الآن • @${botInfo.username}")

        var offset = 0L
        var retryDelayMs = 2000L

        while (serviceScope.isActive) {
            val updatesRes = app.telegramClient.getUpdates(token, offset = offset, timeoutSec = 25)
            updatesRes.onSuccess { updates ->
                retryDelayMs = 2000L
                for (incoming in updates) {
                    offset = maxOf(offset, getUpdateId(incoming) + 1L)
                    when (incoming) {
                        is TelegramIncoming.TextMessage -> launchMessageHandler(token, incoming)
                        is TelegramIncoming.AudioSample -> launchAudioSampleHandler(token, incoming)
                        is TelegramIncoming.CallbackTap -> launchCallbackHandler(token, incoming)
                        is TelegramIncoming.Ignored -> Unit
                    }
                }
            }.onFailure { err ->
                if (!serviceScope.isActive) return@onFailure
                val msg = err.message.orEmpty()
                if (msg.contains("Unauthorized", ignoreCase = true) || msg.contains("401")) {
                    failBot("التوكن غير صالح أو تم إبطاله من BotFather.")
                    stopSelf()
                    return
                }
                if (msg.contains("Conflict", ignoreCase = true)) {
                    failBot("البوت يعمل في مكان آخر بنفس التوكن (Conflict 409).")
                    stopSelf()
                    return
                }
                app.runtimeBus.log("انقطاع مؤقت في الاتصال — إعادة المحاولة خلال ${retryDelayMs / 1000}ث", isError = true)
                delay(retryDelayMs)
                retryDelayMs = (retryDelayMs * 2).coerceAtMost(20_000L)
            }
        }
    }

    private fun launchMessageHandler(token: String, msg: TelegramIncoming.TextMessage) {
        serviceScope.launch {
            val text = msg.text.trim()
            val snapshot = app.prefsStore.getSnapshot()
            if (text.startsWith("/clone")) {
                app.telegramClient.sendMessage(
                    token = token,
                    chatId = msg.chatId,
                    text = "🧬 استنساخ نبرة الصوت (من بصمتك):\n\n" +
                        "أرسل الآن بصمة صوتية واضحة (10 إلى 30 ثانية بدون موسيقى أو ضوضاء) أو ملف صوتي بصوتك أو بموافقة صاحبه.\n" +
                        "• يمكنك كتابة اسم الصوت في وصف الرسالة (Caption).\n" +
                        "• سأحفظ العيّنة محلياً وأعطيك زر استنساخ فوري عبر ElevenLabs أو خادمك المخصّص، ثم أي نص ترسله بعدها يتحول لنفس الصوت!"
                )
                return@launch
            }

            if (text.startsWith("/packs")) {
                if (snapshot.customPacks.isEmpty()) {
                    app.telegramClient.sendMessage(token, msg.chatId, "لا توجد حزم صوتية مخصّصة مضافة بعد داخل التطبيق.")
                } else {
                    app.telegramClient.sendMessage(
                        token = token,
                        chatId = msg.chatId,
                        text = "📦 اختر إحدى حزمك الصوتية المخصّصة:",
                        keyboard = buildPacksKeyboard(snapshot.customPacks)
                    )
                }
                return@launch
            }

            if (text.startsWith("/start") || text.startsWith("/voice") || text.startsWith("/dialect") || text.startsWith("/menu")) {
                val chosenId = snapshot.userSelections[msg.chatId.toString()]
                val currentLine = chosenId?.let {
                    val v = findVoice(it, snapshot)
                    "\n\n✨ صوتك الحالي: ${voiceLabel(v)}"
                }.orEmpty()
                app.telegramClient.sendMessage(
                    token = token,
                    chatId = msg.chatId,
                    text = "أهلاً بك يا ${msg.userName} في بوت مغير الأصوات (Mood Voice)!$currentLine\n\nاختر الصوت واللهجة بالأسفل (أو حزمك الصوتية المخصّصة)، ثم أرسل أي نص وسأحوله لبصمة صوتية:",
                    keyboard = buildMainVoicesKeyboard(snapshot)
                )
                app.runtimeBus.log("عرض قائمة الأصوات والحزم للمستخدم ${msg.userName}")
                return@launch
            }

            if (text.startsWith("/")) return@launch

            // 1. Check if text matches a clip title in any Custom Voice Pack!
            findMatchingCustomClip(text, snapshot.customPacks)?.let { (pack, clip) ->
                sendCustomClip(token, msg.chatId, msg.messageId, msg.userName, pack, clip)
                return@launch
            }

            // 2. Otherwise synthesize typed text with user's chosen voice
            val savedVoiceId = snapshot.userSelections[msg.chatId.toString()]
            if (savedVoiceId.isNullOrBlank()) {
                pendingTexts[msg.chatId] = msg.messageId to text
                app.telegramClient.sendMessage(
                    token = token,
                    chatId = msg.chatId,
                    text = "اختر أولاً اللهجة والصوت وسأحوّل رسالتك فوراً إلى بصمة صوتية بعد الاختيار:",
                    keyboard = buildMainVoicesKeyboard(snapshot),
                    replyToMessageId = msg.messageId
                )
                return@launch
            }

            val voice = findVoice(savedVoiceId, snapshot)
            synthesizeAndSendVoice(token, msg.chatId, msg.messageId, msg.userName, text, voice, snapshot)
        }
    }

    private fun launchAudioSampleHandler(token: String, incoming: TelegramIncoming.AudioSample) {
        serviceScope.launch {
            app.telegramClient.sendChatAction(token, incoming.chatId, "typing")
            val dlRes = app.telegramClient.downloadFile(token, incoming.fileId)
            val (bytes, ext) = dlRes.getOrElse { err ->
                app.runtimeBus.log("فشل تنزيل عيّنة صوت من ${incoming.userName}: ${err.message}", isError = true)
                app.telegramClient.sendMessage(
                    token = token,
                    chatId = incoming.chatId,
                    text = "⚠️ تعذر حفظ العيّنة الصوتية: ${err.message}",
                    replyToMessageId = incoming.messageId
                )
                return@launch
            }

            val dir = File(app.filesDir, "cloned_samples").apply { mkdirs() }
            val sampleName = incoming.caption
                .ifBlank { "صوت_${incoming.userName}_${incoming.messageId % 1000}" }
                .take(40)
            val sample = VoiceSample(
                name = sampleName,
                filePath = "",
                extension = ext,
                mimeType = incoming.mimeType.ifBlank { if (ext == "ogg") "audio/ogg" else "audio/mpeg" },
                durationSec = incoming.durationSec,
                source = "telegram"
            )
            val destFile = File(dir, "${sample.id}.$ext")
            runCatching { destFile.writeBytes(bytes) }.onFailure { err ->
                app.telegramClient.sendMessage(token, incoming.chatId, "⚠️ تعذر حفظ الملف على الهاتف: ${err.message}", replyToMessageId = incoming.messageId)
                return@launch
            }

            val savedSample = sample.copy(filePath = destFile.absolutePath)
            app.prefsStore.upsertVoiceSample(savedSample)
            app.runtimeBus.log("تم حفظ عيّنة صوتية من ${incoming.userName}: «${savedSample.name}» (${incoming.durationSec}ث)")

            val snapshot = app.prefsStore.getSnapshot()
            val buttons = mutableListOf<List<InlineButton>>()
            if (snapshot.elevenLabsApiKey.isNotBlank()) {
                buttons.add(listOf(InlineButton("🧬 استنساخ عبر ElevenLabs الآن", "$CB_CLONE_11_PREFIX${savedSample.id}")))
            }
            if (snapshot.customServer.enabled && snapshot.customServer.baseUrl.isNotBlank()) {
                buttons.add(listOf(InlineButton("🖥️ استنساخ عبر الخادم المخصّص", "$CB_CLONE_SRV_PREFIX${savedSample.id}")))
            }
            buttons.add(listOf(InlineButton("⬅️ قائمة الأصوات", CB_MENU)))

            val hint = if (snapshot.elevenLabsApiKey.isBlank() && !(snapshot.customServer.enabled && snapshot.customServer.baseUrl.isNotBlank())) {
                "\n\n📌 تم حفظ العيّنة الحقيقية داخل التطبيق (تبويب «الحزم»).\nلإتمام الاستنساخ الفوري وتوليد النصوص بنفس النبرة، اربط مفتاح ElevenLabs أو خادمك المخصّص (XTTS-v2 / Fish Speech) ثم اضغط «استنساخ».\n(ملاحظة: الهاتف وحده لا يستطيع تشغيل نماذج الاستنساخ الثقيلة محلياً)."
            } else {
                "\n\nاضغط زر الاستنساخ بالأسفل لإنشاء صوت حقيقي بنفس النبرة، وبعدها أرسل أي نص وسأحوله فوراً!"
            }

            app.telegramClient.sendMessage(
                token = token,
                chatId = incoming.chatId,
                text = "✅ تم استلام وحفظ عيّنة الصوت «${savedSample.name}» (${incoming.durationSec} ثانية).$hint",
                keyboard = buttons,
                replyToMessageId = incoming.messageId
            )
        }
    }

    private fun launchCallbackHandler(token: String, cb: TelegramIncoming.CallbackTap) {
        serviceScope.launch {
            val data = cb.data
            val snapshot = app.prefsStore.getSnapshot()
            when {
                data == CB_MENU -> {
                    app.telegramClient.answerCallbackQuery(token, cb.callbackId)
                    app.telegramClient.editMessageText(
                        token = token,
                        chatId = cb.chatId,
                        messageId = cb.messageId,
                        text = "اختر الصوت واللهجة أو الحزم المخصّصة:",
                        keyboard = buildMainVoicesKeyboard(snapshot)
                    )
                }

                data == CB_ELEVEN_MENU -> {
                    app.telegramClient.answerCallbackQuery(token, cb.callbackId)
                    app.telegramClient.editMessageText(
                        token = token,
                        chatId = cb.chatId,
                        messageId = cb.messageId,
                        text = "✨ أصوات ElevenLabs المرتبطة بالتطبيق:",
                        keyboard = buildExtraVoicesKeyboard(snapshot.elevenVoices, "✨")
                    )
                }

                data == CB_SRV_MENU -> {
                    app.telegramClient.answerCallbackQuery(token, cb.callbackId)
                    app.telegramClient.editMessageText(
                        token = token,
                        chatId = cb.chatId,
                        messageId = cb.messageId,
                        text = "🖥️ أصوات الخادم الصوتي المخصّص:",
                        keyboard = buildExtraVoicesKeyboard(snapshot.customServer.parsedVoices(), "🖥️")
                    )
                }

                data == CB_PACKS_MENU -> {
                    app.telegramClient.answerCallbackQuery(token, cb.callbackId)
                    app.telegramClient.editMessageText(
                        token = token,
                        chatId = cb.chatId,
                        messageId = cb.messageId,
                        text = "📦 حزم الأصوات المخصّصة المضافة داخل التطبيق:",
                        keyboard = buildPacksKeyboard(snapshot.customPacks)
                    )
                }

                data.startsWith(CB_PACK_PREFIX) -> {
                    val packId = data.removePrefix(CB_PACK_PREFIX)
                    val pack = snapshot.customPacks.firstOrNull { it.id == packId }
                    app.telegramClient.answerCallbackQuery(token, cb.callbackId)
                    if (pack != null) {
                        app.telegramClient.editMessageText(
                            token = token,
                            chatId = cb.chatId,
                            messageId = cb.messageId,
                            text = "📦 حزمة «${pack.name}» — اضغط أي بصمة لإرسالها فوراً:",
                            keyboard = buildPackClipsKeyboard(pack)
                        )
                    }
                }

                data.startsWith(CB_CLIP_PREFIX) -> {
                    val clipId = data.removePrefix(CB_CLIP_PREFIX)
                    val found = snapshot.customPacks.firstNotNullOfOrNull { p ->
                        p.clips.firstOrNull { it.id == clipId }?.let { p to it }
                    }
                    app.telegramClient.answerCallbackQuery(token, cb.callbackId)
                    if (found != null) {
                        sendCustomClip(token, cb.chatId, cb.messageId, cb.userName, found.first, found.second)
                    }
                }

                data.startsWith(CB_VOICE_PREFIX) -> {
                    val voiceId = data.removePrefix(CB_VOICE_PREFIX)
                    val voice = findVoice(voiceId, snapshot)
                    app.prefsStore.setUserVoice(cb.chatId, voice.id)
                    app.telegramClient.answerCallbackQuery(token, cb.callbackId, "تم اختيار ${voice.nameAr} ✓")
                    app.telegramClient.editMessageText(
                        token = token,
                        chatId = cb.chatId,
                        messageId = cb.messageId,
                        text = "✅ تم اختيار الصوت:\n${voiceLabel(voice)}\n(${voice.engineVoiceId})\n\nأرسل أي نص الآن لتحويله لبصمة صوتية!",
                        keyboard = listOf(listOf(InlineButton("تغيير الصوت / الحزم", CB_MENU)))
                    )
                    app.runtimeBus.log("${cb.userName} اختار: ${voice.nameAr} (${voice.engineVoiceId})")

                    pendingTexts.remove(cb.chatId)?.let { pending ->
                        synthesizeAndSendVoice(token, cb.chatId, pending.first, cb.userName, pending.second, voice, snapshot)
                    }
                }

                data.startsWith(CB_CLONE_11_PREFIX) || data.startsWith(CB_CLONE_SRV_PREFIX) -> {
                    val isEleven = data.startsWith(CB_CLONE_11_PREFIX)
                    val sampleId = data.removePrefix(if (isEleven) CB_CLONE_11_PREFIX else CB_CLONE_SRV_PREFIX)
                    val sample = snapshot.voiceSamples.firstOrNull { it.id == sampleId }
                    if (sample == null) {
                        app.telegramClient.answerCallbackQuery(token, cb.callbackId, "العيّنة غير موجودة")
                        return@launch
                    }
                    app.telegramClient.answerCallbackQuery(token, cb.callbackId, "جاري استنساخ نبرة الصوت...")
                    app.telegramClient.sendChatAction(token, cb.chatId, "typing")
                    val audioFile = File(sample.filePath)
                    val cloneRes = if (isEleven) {
                        app.voiceSynthesizer.cloneVoiceElevenLabs(
                            apiKey = snapshot.elevenLabsApiKey,
                            name = sample.name,
                            audioFile = audioFile,
                            mimeType = sample.mimeType
                        )
                    } else {
                        app.voiceSynthesizer.cloneVoiceCustomServer(
                            cfg = snapshot.customServer,
                            name = sample.name,
                            audioFile = audioFile,
                            mimeType = sample.mimeType
                        )
                    }
                    cloneRes.onSuccess { persona ->
                        if (isEleven) {
                            app.prefsStore.upsertElevenVoice(persona)
                        } else {
                            app.prefsStore.addCustomServerVoiceName(persona.engineVoiceId)
                        }
                        app.prefsStore.upsertVoiceSample(
                            sample.copy(
                                clonedVoiceId = persona.id,
                                clonedEngine = if (isEleven) "elevenlabs" else "custom_server"
                            )
                        )
                        app.prefsStore.setUserVoice(cb.chatId, persona.id)
                        app.runtimeBus.log("تم استنساخ وتفعيل صوت «${persona.nameAr}» لـ ${cb.userName} (${persona.engineVoiceId})")
                        app.telegramClient.editMessageText(
                            token = token,
                            chatId = cb.chatId,
                            messageId = cb.messageId,
                            text = "🎉 تم استنساخ نبرة «${persona.nameAr}» بنجاح وتعيينها لك!\nالمعرّف: ${persona.engineVoiceId}\n\nأرسل أي نص الآن وسأقرأه بنفس الصوت!",
                            keyboard = listOf(listOf(InlineButton("تغيير الصوت / الحزم", CB_MENU)))
                        )
                    }.onFailure { err ->
                        val msg = err.message ?: "خطأ غير معروف"
                        app.runtimeBus.log("فشل الاستنساخ لـ ${cb.userName}: $msg", isError = true)
                        app.telegramClient.sendMessage(
                            token = token,
                            chatId = cb.chatId,
                            text = "⚠️ تعذر استنساخ العيّنة:\n$msg",
                            replyToMessageId = cb.messageId
                        )
                    }
                }

                else -> app.telegramClient.answerCallbackQuery(token, cb.callbackId)
            }
        }
    }

    private suspend fun sendCustomClip(
        token: String,
        chatId: Long,
        replyToId: Long,
        userName: String,
        pack: CustomVoicePack,
        clip: CustomAudioClip
    ) {
        val file = File(clip.filePath)
        if (!file.exists()) {
            app.runtimeBus.log("ملف المقطع «${clip.title}» غير موجود على الجهاز", isError = true)
            app.telegramClient.sendMessage(token, chatId, "⚠️ ملف البصمة غير موجود على الهاتف.", replyToMessageId = replyToId)
            return
        }
        app.telegramClient.sendChatAction(token, chatId, "record_voice")
        val audio = SynthesizedAudio(
            bytes = file.readBytes(),
            extension = clip.extension,
            mimeType = clip.mimeType,
            engineLabelAr = "حزمة «${pack.name}»"
        )
        app.telegramClient.sendVoiceNote(
            token = token,
            chatId = chatId,
            audio = audio,
            caption = "📦 ${pack.name} • ${clip.title}",
            replyToMessageId = replyToId,
            keyboard = listOf(listOf(InlineButton("📦 رجوع للحزمة", "$CB_PACK_PREFIX${pack.id}")))
        ).onSuccess {
            val total = app.prefsStore.incrementVoicesSent()
            app.runtimeBus.incrementSessionVoices()
            app.runtimeBus.log("تم إرسال مقطع مخصّص «${clip.title}» لـ $userName (#$total)")
            updateNotification("يعمل الآن • @$activeUsername • بصمات: $total")
        }.onFailure { err ->
            app.runtimeBus.log("فشل إرسال المقطع المخصّص: ${err.message}", isError = true)
        }
    }

    private suspend fun synthesizeAndSendVoice(
        token: String,
        chatId: Long,
        replyToId: Long,
        userName: String,
        text: String,
        voice: VoicePersona,
        snapshot: StoredVoiceSettings
    ) {
        app.telegramClient.sendChatAction(token, chatId, "record_voice")
        app.voiceSynthesizer.synthesize(
            text = text,
            voice = voice,
            elevenLabsApiKey = snapshot.elevenLabsApiKey,
            customServer = snapshot.customServer,
            speedPercent = snapshot.speedPercent,
            pitchHz = snapshot.pitchHz
        ).onSuccess { audio ->
            app.telegramClient.sendVoiceNote(
                token = token,
                chatId = chatId,
                audio = audio,
                caption = "${voiceLabel(voice)}\n${audio.engineLabelAr}",
                replyToMessageId = replyToId,
                keyboard = listOf(listOf(InlineButton("تغيير الصوت / الحزم", CB_MENU)))
            ).onSuccess {
                val total = app.prefsStore.incrementVoicesSent()
                app.runtimeBus.incrementSessionVoices()
                app.runtimeBus.log("أُرسلت بصمة لـ $userName عبر ${audio.engineLabelAr} (#$total)")
                updateNotification("يعمل الآن • @$activeUsername • بصمات: $total")
            }.onFailure { err ->
                app.runtimeBus.log("فشل رفع البصمة لـ $userName: ${err.message}", isError = true)
            }
        }.onFailure { err ->
            val errMsg = err.message ?: "خطأ غير معروف"
            app.runtimeBus.log("فشل توليد صوت ${voice.engineVoiceId}: $errMsg", isError = true)
            app.telegramClient.sendMessage(
                token = token,
                chatId = chatId,
                text = "⚠️ تعذر توليد الصوت:\n$errMsg",
                replyToMessageId = replyToId
            )
        }
    }

    private fun findVoice(id: String?, s: StoredVoiceSettings): VoicePersona =
        ArabicVoiceCatalog.findVoice(
            id = id,
            elevenVoices = s.elevenVoices,
            customServerVoices = s.customServer.parsedVoices(),
            syncedNutqVoices = s.syncedNutqVoices
        )

    private fun findMatchingCustomClip(text: String, packs: List<CustomVoicePack>): Pair<CustomVoicePack, CustomAudioClip>? {
        val norm = text.trim().lowercase()
        for (pack in packs) {
            for (clip in pack.clips) {
                if (clip.title.trim().lowercase() == norm) return pack to clip
            }
        }
        return null
    }

    private fun buildMainVoicesKeyboard(s: StoredVoiceSettings): List<List<InlineButton>> {
        val baseList = s.syncedNutqVoices.ifEmpty { ArabicVoiceCatalog.realEdgeVoices }.take(18)
        val rows = baseList.map { v ->
            val flag = v.dialect?.flag.orEmpty()
            val dLabel = v.dialect?.labelAr.orEmpty()
            val label = if (dLabel.isNotBlank()) "$flag $dLabel • ${v.nameAr}" else v.nameAr
            InlineButton(label, "$CB_VOICE_PREFIX${v.id}")
        }.chunked(2).toMutableList()
        if (s.customPacks.isNotEmpty()) {
            rows.add(listOf(InlineButton("📦 حزم الأصوات المخصّصة (${s.customPacks.size})", CB_PACKS_MENU)))
        }
        val srvVoices = s.customServer.parsedVoices()
        if (srvVoices.isNotEmpty()) {
            rows.add(listOf(InlineButton("🖥️ خادم الصوت المخصّص (${srvVoices.size})", CB_SRV_MENU)))
        }
        if (s.elevenVoices.isNotEmpty()) {
            rows.add(listOf(InlineButton("✨ أصوات ElevenLabs (${s.elevenVoices.size})", CB_ELEVEN_MENU)))
        }
        return rows
    }

    private fun buildExtraVoicesKeyboard(voices: List<VoicePersona>, prefix: String): List<List<InlineButton>> {
        val rows = voices.take(24).map { v ->
            InlineButton("$prefix ${v.nameAr}", "$CB_VOICE_PREFIX${v.id}")
        }.chunked(2).toMutableList()
        rows.add(listOf(InlineButton("⬅️ رجوع للقائمة الرئيسية", CB_MENU)))
        return rows
    }

    private fun buildPacksKeyboard(packs: List<CustomVoicePack>): List<List<InlineButton>> {
        val rows = packs.take(20).map { p ->
            InlineButton("📦 ${p.name} (${p.clips.size})", "$CB_PACK_PREFIX${p.id}")
        }.chunked(1).toMutableList()
        rows.add(listOf(InlineButton("⬅️ رجوع للقائمة الرئيسية", CB_MENU)))
        return rows
    }

    private fun buildPackClipsKeyboard(pack: CustomVoicePack): List<List<InlineButton>> {
        val rows = pack.clips.take(30).map { c ->
            InlineButton("🔊 ${c.title}", "$CB_CLIP_PREFIX${c.id}")
        }.chunked(2).toMutableList()
        rows.add(listOf(InlineButton("⬅️ رجوع للحزم", CB_PACKS_MENU)))
        return rows
    }

    private fun voiceLabel(v: VoicePersona): String = if (v.dialect != null) {
        "${v.dialect.flag} ${v.dialect.labelAr} • ${v.nameAr}"
    } else {
        "${v.engineSource.labelAr} • ${v.nameAr}"
    }

    private fun getUpdateId(incoming: TelegramIncoming): Long = when (incoming) {
        is TelegramIncoming.TextMessage -> incoming.updateId
        is TelegramIncoming.AudioSample -> incoming.updateId
        is TelegramIncoming.CallbackTap -> incoming.updateId
        is TelegramIncoming.Ignored -> incoming.updateId
    }

    private fun stopBotCleanly(reason: String) {
        pollingJob?.cancel()
        releaseWakeLock()
        app.runtimeBus.setState(BotRunState.STOPPED)
        app.runtimeBus.log(reason)
    }

    private fun failBot(reason: String) {
        releaseWakeLock()
        app.runtimeBus.setState(BotRunState.ERROR, error = reason)
        app.runtimeBus.log(reason, isError = true)
    }

    private fun startForegroundSafe(contentText: String) {
        val notif = buildNotification(contentText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun updateNotification(contentText: String) {
        runCatching {
            val nm = getSystemService(android.app.NotificationManager::class.java)
            nm?.notify(NOTIF_ID, buildNotification(contentText))
        }
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, TelegramVoiceBotService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, MoodVoiceApp.CHANNEL_BOT_STATUS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("مغير الاصوات • بوت تليجرام")
            .setContentText(contentText)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف البوت", stopIntent)
            .build()
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (wakeLock?.isHeld != true) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MoodVoice::TelegramBotLock").apply {
                    setReferenceCounted(false)
                    acquire(6 * 60 * 60 * 1000L)
                }
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    companion object {
        private const val NOTIF_ID = 4102
        const val ACTION_START = "com.example.moodvoice.ACTION_START"
        const val ACTION_STOP = "com.example.moodvoice.ACTION_STOP"
        const val EXTRA_BOT_TOKEN = "extra_bot_token"

        private const val CB_MENU = "mv:menu"
        private const val CB_ELEVEN_MENU = "mv:11menu"
        private const val CB_SRV_MENU = "mv:srvmenu"
        private const val CB_PACKS_MENU = "mv:packs"
        private const val CB_PACK_PREFIX = "mv:p:"
        private const val CB_CLIP_PREFIX = "mv:c:"
        private const val CB_VOICE_PREFIX = "mv:v:"
        private const val CB_CLONE_11_PREFIX = "mv:cl11:"
        private const val CB_CLONE_SRV_PREFIX = "mv:clsrv:"

        fun start(context: Context, token: String) {
            val intent = Intent(context, TelegramVoiceBotService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_BOT_TOKEN, token.trim())
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, TelegramVoiceBotService::class.java).apply { action = ACTION_STOP })
        }
    }
}
