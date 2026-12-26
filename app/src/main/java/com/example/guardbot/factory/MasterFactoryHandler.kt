package com.example.guardbot.factory

import android.content.Context
import com.example.guardbot.data.BotPreferences
import com.example.guardbot.data.BotPrefsStore
import com.example.guardbot.factory.data.BotType
import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryRepository
import com.example.guardbot.telegram.ApiResult
import com.example.guardbot.telegram.ChannelParser
import com.example.guardbot.telegram.InlineButton
import com.example.guardbot.telegram.TelegramApiClient
import com.example.guardbot.telegram.TelegramKeyboardBuilder
import com.example.guardbot.telegram.WelcomeAssetHelper
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Full Telegram interface for the Master Bot Factory.
 * Users can pick from all 10 bot types, submit a real BotFather token, verify via `getMe`,
 * manage their own child bots (enable/disable/restart/update token/delete/stats),
 * while the Primary Owner gets the full Developer Panel (maintenance, public mode, quota,
 * ban/unban, broadcast to all makers).
 */
class MasterFactoryHandler(
    private val context: Context,
    private val api: TelegramApiClient,
    private val repo: FactoryRepository,
    private val prefsStore: BotPrefsStore,
    private val onChildBotChanged: suspend (FactoryBotEntity) -> Unit,
    private val onChildBotDeleted: (Long) -> Unit
) {
    // userId -> pending state ("CREATE:<TYPE>", "TOKEN:<botId>", "DEV_BC", "DEV_BAN", "DEV_UNBAN")
    private val pendingStates = ConcurrentHashMap<Long, String>()
    // "$channel:$userId" -> (ts, ok)
    private val forceSubCache = ConcurrentHashMap<String, Pair<Long, Boolean>>()

    private fun esc(raw: String) = TelegramKeyboardBuilder.escapeHtml(raw)

    suspend fun handleUpdate(update: JSONObject, prefs: BotPreferences) {
        val token = prefs.factoryMasterToken.trim()
        if (token.isBlank()) return

        update.optJSONObject("callback_query")?.let { cb ->
            handleCallback(cb, token, prefs)
            return
        }
        val msg = update.optJSONObject("message") ?: return
        val chat = msg.optJSONObject("chat") ?: return
        if (chat.optString("type") != "private") return
        handleMessage(msg, token, prefs)
    }

    private suspend fun handleMessage(msg: JSONObject, token: String, prefs: BotPreferences) {
        val from = msg.optJSONObject("from") ?: return
        val uid = from.optLong("id")
        val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
        val firstName = from.optString("first_name", "مستخدم")
        val text = msg.optString("text").trim()
        val isDev = prefs.ownerId != 0L && uid == prefs.ownerId

        if (!isDev && repo.isUserBanned(uid)) {
            api.sendMessage(token, chatId, "🚫 تم حظرك من استخدام مصنع البوتات.")
            return
        }
        if (!isDev && !prefs.factoryEnabled) {
            api.sendMessage(token, chatId, "🛠 المصنع في وضع الصيانة حالياً، يرجى المحاولة لاحقاً.")
            return
        }

        if (text == "/cancel") {
            pendingStates.remove(uid)
            sendMainMenu(token, chatId, uid, firstName, prefs, isDev)
            return
        }

        val state = pendingStates[uid]
        if (state != null && text.isNotBlank() && !text.startsWith("/start")) {
            when {
                state.startsWith("CREATE:") -> {
                    val type = BotType.fromCode(state.removePrefix("CREATE:"))
                    if (!isDev && !prefs.factoryPublicMode) {
                        pendingStates.remove(uid)
                        api.sendMessage(token, chatId, "🔒 وضع الصنع مقفل حالياً على المطور فقط.")
                        return
                    }
                    handleCreateWithToken(token, chatId, uid, firstName, type, text, prefs, isDev)
                    return
                }
                state.startsWith("TOKEN:") -> {
                    val targetBotId = state.removePrefix("TOKEN:").toLongOrNull() ?: return
                    handleUpdateToken(token, chatId, uid, targetBotId, text, isDev)
                    return
                }
                state == "DEV_BC" && isDev -> {
                    pendingStates.remove(uid)
                    val owners = repo.getAllBotsOnce().map { it.ownerUserId }.distinct()
                    var sent = 0
                    owners.forEach { oId ->
                        val r = api.sendMessage(token, oId, "👑 <b>إشعار من مطور المصنع:</b>\n━━━━━━━━━━━━━━\n${esc(text)}")
                        if (r is ApiResult.Success) sent++
                    }
                    api.sendMessage(token, chatId, "✅ تمت إذاعة رسالتك إلى <b>$sent</b> من <b>${owners.size}</b> صانع بوت.")
                    return
                }
                state == "DEV_BAN" && isDev -> {
                    pendingStates.remove(uid)
                    val target = text.toLongOrNull()
                    if (target == null) {
                        api.sendMessage(token, chatId, "⚠️ أرسل رقم ID صالح.")
                        return
                    }
                    repo.banUser(target, "حظر من لوحة المطور")
                    api.sendMessage(token, chatId, "🚫 تم حظر المستخدم <code>$target</code> من المصنع.")
                    return
                }
                state == "DEV_UNBAN" && isDev -> {
                    pendingStates.remove(uid)
                    val target = text.toLongOrNull()
                    if (target == null) {
                        api.sendMessage(token, chatId, "⚠️ أرسل رقم ID صالح.")
                        return
                    }
                    repo.unbanUser(target)
                    api.sendMessage(token, chatId, "✅ تم فك الحظر عن <code>$target</code>.")
                    return
                }
            }
        }

        if (!isDev && !checkForceSub(token, prefs, uid)) {
            sendForceSubGate(token, chatId, firstName, prefs)
            return
        }

        sendMainMenu(token, chatId, uid, firstName, prefs, isDev)
    }

    private suspend fun handleCreateWithToken(
        masterToken: String,
        chatId: Long,
        uid: Long,
        firstName: String,
        type: BotType,
        rawToken: String,
        prefs: BotPreferences,
        isDev: Boolean
    ) {
        val cleanToken = rawToken.trim()
        if (!cleanToken.contains(":") || cleanToken.length < 30) {
            api.sendMessage(masterToken, chatId, "⚠️ صيغة التوكن غير صحيحة.\nأرسل التوكن الكامل من @BotFather أو /cancel للإلغاء.")
            return
        }
        val myBots = repo.getBotsByOwner(uid)
        if (!isDev && myBots.size >= prefs.factoryMaxBotsPerUser) {
            pendingStates.remove(uid)
            api.sendMessage(masterToken, chatId, "⚠️ وصلت إلى الحد الأقصى المسموح (${prefs.factoryMaxBotsPerUser} بوتات). احذف بوتاً أولاً.")
            return
        }
        api.sendMessage(masterToken, chatId, "⏳ جاري التحقق من التوكن وتشغيل البوت فعلياً...")
        val meRes = api.getMe(cleanToken)
        if (meRes is ApiResult.Error) {
            api.sendMessage(masterToken, chatId, "❌ التوكن غير صالح أو مرفوض من تلجرام:\n<code>${esc(meRes.message)}</code>\nجرّب إرسال توكن صحيح أو /cancel.")
            return
        }
        val me = (meRes as ApiResult.Success).data
        if (me.id == prefs.factoryMasterBotId || me.id == prefs.botId) {
            api.sendMessage(masterToken, chatId, "⚠️ لا يمكنك استخدام توكن بوت المصنع أو البوت الأساسي.")
            return
        }
        val existing = repo.getBot(me.id)
        if (existing != null && existing.ownerUserId != uid && !isDev) {
            pendingStates.remove(uid)
            api.sendMessage(masterToken, chatId, "⚠️ هذا البوت مُسجل مسبقاً في المصنع لمستخدم آخر.")
            return
        }
        api.deleteWebhook(cleanToken)
        val entity = FactoryBotEntity(
            botId = me.id,
            ownerUserId = uid,
            ownerName = firstName,
            token = cleanToken,
            username = me.username,
            firstName = me.firstName,
            botType = type.code,
            isEnabled = true
        )
        repo.saveBot(entity)
        repo.log(me.id, me.firstName, "INFO", "تم صنع وتشغيل بوت ${type.shortTitleAr} (@${me.username}) للمستخدم $firstName")
        pendingStates.remove(uid)
        onChildBotChanged(entity)

        val rows = listOf(
            listOf(InlineButton("🚀 افتح بوتك الآن", url = "https://t.me/${me.username}")),
            listOf(InlineButton("🤖 إدارة بوتاتي", callbackData = "mf:my"), InlineButton("🏠 الرئيسية", callbackData = "mf:home"))
        )
        sendPhotoOrText(
            masterToken,
            chatId,
            buildString {
                appendLine("🎉 <b>تم صنع وتشغيل بوتك الحقيقي بنجاح!</b>")
                appendLine("━━━━━━━━━━━━━━━━━━━━")
                appendLine("النوع: ${type.emoji} <b>${type.titleAr}</b>")
                appendLine("الاسم: <b>${esc(me.firstName)}</b>")
                appendLine("المعرف: @${me.username}")
                appendLine("الحالة: 🟢 <b>يعمل الآن 24/7 في الاستضافة</b>")
                if (type == BotType.GUARD) {
                    append("\n💡 أضف بوتك إلى مجموعتك وارفعه مشرفاً ثم أرسل <b>تفعيل</b> أو <b>لوحة</b>.")
                }
            },
            rows
        )
    }

    private suspend fun handleUpdateToken(
        masterToken: String,
        chatId: Long,
        uid: Long,
        targetBotId: Long,
        rawToken: String,
        isDev: Boolean
    ) {
        val bot = repo.getBot(targetBotId) ?: run {
            pendingStates.remove(uid)
            return
        }
        if (bot.ownerUserId != uid && !isDev) {
            pendingStates.remove(uid)
            return
        }
        val meRes = api.getMe(rawToken.trim())
        if (meRes is ApiResult.Error) {
            api.sendMessage(masterToken, chatId, "❌ التوكن غير صالح: <code>${esc(meRes.message)}</code>")
            return
        }
        val me = (meRes as ApiResult.Success).data
        if (me.id != targetBotId) {
            api.sendMessage(masterToken, chatId, "⚠️ التوكن لا يعود لنفس البوت (@${bot.username}).")
            return
        }
        pendingStates.remove(uid)
        val updated = bot.copy(token = rawToken.trim(), firstName = me.firstName, username = me.username, isEnabled = true, lastError = null)
        repo.saveBot(updated)
        onChildBotChanged(updated)
        api.sendMessage(masterToken, chatId, "✅ تم تحديث التوكن وإعادة تشغيل @${me.username} بنجاح!")
    }

    private suspend fun handleCallback(cb: JSONObject, token: String, prefs: BotPreferences) {
        val cbId = cb.optString("id")
        val data = cb.optString("data")
        val from = cb.optJSONObject("from") ?: return
        val uid = from.optLong("id")
        val firstName = from.optString("first_name", "مستخدم")
        val msg = cb.optJSONObject("message") ?: return
        val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
        val messageId = msg.optLong("message_id")
        val isPhoto = msg.has("photo")
        val isDev = prefs.ownerId != 0L && uid == prefs.ownerId

        if (data == "mf:fs_check") {
            forceSubCache.keys.removeAll { it.endsWith(":$uid") }
            if (!checkForceSub(token, prefs, uid, true)) {
                api.answerCallbackQuery(token, cbId, "⚠️ لم تشترك في قناة المصنع بعد!", showAlert = true)
                return
            }
            api.answerCallbackQuery(token, cbId, "✅ تم التحقق! أهلاً بك في المصنع.")
            sendMainMenu(token, chatId, uid, firstName, prefs, isDev)
            return
        }

        if (!isDev && !checkForceSub(token, prefs, uid)) {
            api.answerCallbackQuery(token, cbId, "🔒 اشترك في قناة المصنع أولاً!", showAlert = true)
            return
        }

        when {
            data == "mf:home" -> {
                pendingStates.remove(uid)
                api.answerCallbackQuery(token, cbId)
                editSmart(token, chatId, messageId, isPhoto, mainCaption(prefs, firstName), mainKeyboard(prefs, isDev))
            }
            data == "mf:new" -> {
                if (!isDev && !prefs.factoryPublicMode) {
                    api.answerCallbackQuery(token, cbId, "🔒 الصنع مقفل للمطور فقط حالياً.", showAlert = true)
                    return
                }
                api.answerCallbackQuery(token, cbId)
                val rows = BotType.entries.chunked(2).map { pair ->
                    pair.map { t -> InlineButton("${t.emoji} ${t.shortTitleAr}", callbackData = "mf:pick:${t.code}") }
                } + listOf(listOf(InlineButton("🔙 رجوع", callbackData = "mf:home")))
                editSmart(token, chatId, messageId, isPhoto, "🏭 <b>اختر صنف البوت الذي تريد صنعه (10 أصناف حقيقية):</b>", rows)
            }
            data.startsWith("mf:pick:") -> {
                val type = BotType.fromCode(data.removePrefix("mf:pick:"))
                pendingStates[uid] = "CREATE:${type.code}"
                api.answerCallbackQuery(token, cbId)
                val caption = buildString {
                    appendLine("${type.emoji} <b>${type.titleAr}</b>")
                    appendLine("━━━━━━━━━━━━━━━━")
                    appendLine(type.descriptionAr)
                    appendLine()
                    appendLine("1️⃣ افتح @BotFather وأنشئ بوتاً جديداً عبر <code>/newbot</code>")
                    appendLine("2️⃣ انسخ <b>التوكن (Token)</b> وأرسله هنا الآن:")
                    append("\n(أرسل /cancel للإلغاء)")
                }
                editSmart(token, chatId, messageId, isPhoto, caption, listOf(listOf(InlineButton("🔙 رجوع للأصناف", callbackData = "mf:new"))))
            }
            data == "mf:my" -> {
                api.answerCallbackQuery(token, cbId)
                val bots = if (isDev) repo.getAllBotsOnce() else repo.getBotsByOwner(uid)
                val rows = bots.take(20).map { b ->
                    val status = if (b.isEnabled) "🟢" else "🔴"
                    listOf(InlineButton("$status ${b.parsedType.emoji} ${b.firstName} (@${b.username})", callbackData = "mf:bot:${b.botId}"))
                } + listOf(listOf(InlineButton("➕ صنع بوت جديد", callbackData = "mf:new"), InlineButton("🔙 رجوع", callbackData = "mf:home")))
                val header = if (bots.isEmpty()) "📭 لا توجد لديك بوتات مصنوعة بعد." else "🤖 <b>البوتات المسجلة (${bots.size}):</b>\nاضغط على أي بوت لإدارته:"
                editSmart(token, chatId, messageId, isPhoto, header, rows)
            }
            data.startsWith("mf:bot:") -> {
                val botId = data.removePrefix("mf:bot:").toLongOrNull() ?: return
                val bot = repo.getBot(botId) ?: return
                if (bot.ownerUserId != uid && !isDev) return
                api.answerCallbackQuery(token, cbId)
                showBotManageCard(token, chatId, messageId, isPhoto, bot)
            }
            data.startsWith("mf:tog:") -> {
                val botId = data.removePrefix("mf:tog:").toLongOrNull() ?: return
                val bot = repo.getBot(botId) ?: return
                if (bot.ownerUserId != uid && !isDev) return
                val updated = bot.copy(isEnabled = !bot.isEnabled, lastError = null)
                repo.saveBot(updated)
                onChildBotChanged(updated)
                api.answerCallbackQuery(token, cbId, if (updated.isEnabled) "🟢 تم تشغيل البوت!" else "🔴 تم إيقاف البوت")
                showBotManageCard(token, chatId, messageId, isPhoto, updated)
            }
            data.startsWith("mf:rst:") -> {
                val botId = data.removePrefix("mf:rst:").toLongOrNull() ?: return
                val bot = repo.getBot(botId) ?: return
                if (bot.ownerUserId != uid && !isDev) return
                onChildBotChanged(bot.copy(isEnabled = true))
                api.answerCallbackQuery(token, cbId, "🔄 تمت إعادة تشغيل البوت بنجاح!", showAlert = true)
            }
            data.startsWith("mf:tok:") -> {
                val botId = data.removePrefix("mf:tok:").toLongOrNull() ?: return
                val bot = repo.getBot(botId) ?: return
                if (bot.ownerUserId != uid && !isDev) return
                pendingStates[uid] = "TOKEN:$botId"
                api.answerCallbackQuery(token, cbId)
                api.sendMessage(token, chatId, "🔑 أرسل التوكن الجديد لبوت <b>@${bot.username}</b> الآن (أو /cancel):")
            }
            data.startsWith("mf:del:") -> {
                val botId = data.removePrefix("mf:del:").toLongOrNull() ?: return
                val bot = repo.getBot(botId) ?: return
                if (bot.ownerUserId != uid && !isDev) return
                onChildBotDeleted(botId)
                repo.deleteBotCompletely(botId)
                api.answerCallbackQuery(token, cbId, "🗑 تم حذف البوت بالكامل!", showAlert = true)
                editSmart(token, chatId, messageId, isPhoto, "🗑 تم حذف بوت <b>@${bot.username}</b> وإيقافه نهائياً.", listOf(listOf(InlineButton("🤖 بوتاتي", callbackData = "mf:my"))))
            }
            data == "mf:guide" -> {
                api.answerCallbackQuery(token, cbId)
                val body = buildString {
                    appendLine("📚 <b>شرح أصناف المصنع الـ 10:</b>")
                    appendLine("━━━━━━━━━━━━━━━━")
                    BotType.entries.forEach { t -> appendLine("${t.emoji} <b>${t.shortTitleAr}:</b> ${t.descriptionAr}") }
                }
                editSmart(token, chatId, messageId, isPhoto, body.take(1020), listOf(listOf(InlineButton("🔙 رجوع", callbackData = "mf:home"))))
            }
            data == "mf:status" -> {
                val all = repo.getAllBotsOnce()
                val active = all.count { it.isEnabled }
                api.answerCallbackQuery(token, cbId, "إجمالي البوتات: ${all.size} | النشطة: $active | الاستضافة: 24/7", showAlert = true)
            }
            data == "mf:dev" && isDev -> {
                api.answerCallbackQuery(token, cbId)
                showDevPanel(token, chatId, messageId, isPhoto, prefs)
            }
            data == "mf:dev_maint" && isDev -> {
                prefsStore.setFactoryEnabled(!prefs.factoryEnabled)
                val fresh = prefsStore.getSnapshot()
                api.answerCallbackQuery(token, cbId, if (fresh.factoryEnabled) "✅ المصنع مفتوح" else "🛠 وضع الصيانة")
                showDevPanel(token, chatId, messageId, isPhoto, fresh)
            }
            data == "mf:dev_pub" && isDev -> {
                prefsStore.setFactoryPublicMode(!prefs.factoryPublicMode)
                val fresh = prefsStore.getSnapshot()
                api.answerCallbackQuery(token, cbId, if (fresh.factoryPublicMode) "🌍 متاح للجميع" else "🔒 للمطور فقط")
                showDevPanel(token, chatId, messageId, isPhoto, fresh)
            }
            data == "mf:dev_quota" && isDev -> {
                val next = when (prefs.factoryMaxBotsPerUser) { 1 -> 3; 3 -> 5; 5 -> 10; else -> 1 }
                prefsStore.setFactoryMaxBotsPerUser(next)
                val fresh = prefsStore.getSnapshot()
                api.answerCallbackQuery(token, cbId, "الحد لكل مستخدم: $next بوت")
                showDevPanel(token, chatId, messageId, isPhoto, fresh)
            }
            data == "mf:dev_bc" && isDev -> {
                pendingStates[uid] = "DEV_BC"
                api.answerCallbackQuery(token, cbId)
                api.sendMessage(token, chatId, "📢 أرسل الرسالة لإذاعتها لجميع صناع البوتات (أو /cancel):")
            }
            data == "mf:dev_ban" && isDev -> {
                pendingStates[uid] = "DEV_BAN"
                api.answerCallbackQuery(token, cbId)
                api.sendMessage(token, chatId, "🚫 أرسل رقم ID المستخدم لحظره من المصنع (أو /cancel):")
            }
            data == "mf:dev_unban" && isDev -> {
                pendingStates[uid] = "DEV_UNBAN"
                api.answerCallbackQuery(token, cbId)
                api.sendMessage(token, chatId, "✅ أرسل رقم ID المستخدم لفك حظره (أو /cancel):")
            }
        }
    }

    private suspend fun showBotManageCard(token: String, chatId: Long, msgId: Long, isPhoto: Boolean, bot: FactoryBotEntity) {
        val text = buildString {
            appendLine("${bot.parsedType.emoji} <b>${esc(bot.firstName)}</b> (@${bot.username})")
            appendLine("النوع: <b>${bot.parsedType.titleAr}</b>")
            appendLine("الحالة: ${if (bot.isEnabled) "🟢 يعمل" else "🔴 متوقف"}")
            appendLine("المشتركين: <b>${bot.totalUsers}</b> | الرسائل: <b>${bot.totalMessages}</b> | الأفعال: <b>${bot.totalActions}</b>")
            if (!bot.lastError.isNullOrBlank()) append("\n⚠️ آخر تنبيه: <code>${esc(bot.lastError)}</code>")
        }
        val rows = listOf(
            listOf(InlineButton("🚀 فتح البوت", url = "https://t.me/${bot.username}")),
            listOf(
                InlineButton(if (bot.isEnabled) "🔴 إيقاف" else "🟢 تشغيل", callbackData = "mf:tog:${bot.botId}"),
                InlineButton("🔄 إعادة تشغيل", callbackData = "mf:rst:${bot.botId}")
            ),
            listOf(
                InlineButton("🔑 تحديث التوكن", callbackData = "mf:tok:${bot.botId}"),
                InlineButton("🗑 حذف نهائي", callbackData = "mf:del:${bot.botId}")
            ),
            listOf(InlineButton("🔙 بوتاتي", callbackData = "mf:my"))
        )
        editSmart(token, chatId, msgId, isPhoto, text, rows)
    }

    private suspend fun showDevPanel(token: String, chatId: Long, msgId: Long, isPhoto: Boolean, prefs: BotPreferences) {
        val all = repo.getAllBotsOnce()
        val text = buildString {
            appendLine("👑 <b>لوحة مطور مصنع البوتات</b>")
            appendLine("━━━━━━━━━━━━━━━━")
            appendLine("البوتات: <b>${all.size}</b> (نشطة: ${all.count { it.isEnabled }})")
            appendLine("حالة المصنع: ${if (prefs.factoryEnabled) "🟢 مفتوح" else "🛠 صيانة"}")
            appendLine("الصنع: ${if (prefs.factoryPublicMode) "🌍 متاح للجميع" else "🔒 للمطور فقط"}")
            append("الحد لكل مستخدم: <b>${prefs.factoryMaxBotsPerUser}</b> بوتات")
        }
        val rows = listOf(
            listOf(
                InlineButton(if (prefs.factoryEnabled) "🛠 تفعيل الصيانة" else "🟢 فتح المصنع", callbackData = "mf:dev_maint"),
                InlineButton(if (prefs.factoryPublicMode) "🔒 قفل للخاص" else "🌍 فتح للعام", callbackData = "mf:dev_pub")
            ),
            listOf(
                InlineButton("🎚 الحد: ${prefs.factoryMaxBotsPerUser}", callbackData = "mf:dev_quota"),
                InlineButton("📢 إذاعة للملاك", callbackData = "mf:dev_bc")
            ),
            listOf(
                InlineButton("🚫 حظر ID", callbackData = "mf:dev_ban"),
                InlineButton("✅ فك حظر ID", callbackData = "mf:dev_unban")
            ),
            listOf(InlineButton("🔙 الرئيسية", callbackData = "mf:home"))
        )
        editSmart(token, chatId, msgId, isPhoto, text, rows)
    }

    private suspend fun sendMainMenu(token: String, chatId: Long, uid: Long, firstName: String, prefs: BotPreferences, isDev: Boolean) {
        sendPhotoOrText(token, chatId, mainCaption(prefs, firstName), mainKeyboard(prefs, isDev))
    }

    private fun mainCaption(prefs: BotPreferences, firstName: String): String = buildString {
        appendLine("🏭 <b>${esc(prefs.factoryMasterFirstName.ifBlank { "مصنع البوتات الشامل" })}</b>")
        appendLine("━━━━━━━━━━━━━━━━━━━━")
        appendLine("أهلاً بك يا <b>${esc(firstName)}</b>!")
        appendLine(esc(prefs.factoryWelcomeText))
        append("\n⚡ استضافة حقيقية 24/7 — <b>10 أصناف بوتات</b> معزولة بالكامل.")
    }

    private fun mainKeyboard(prefs: BotPreferences, isDev: Boolean): List<List<InlineButton>> {
        val rows = mutableListOf(
            listOf(InlineButton("➕ صنع بوت جديد (10 أصناف)", callbackData = "mf:new")),
            listOf(InlineButton("🤖 بوتاتي وإدارتها", callbackData = "mf:my"), InlineButton("📚 شرح الأصناف", callbackData = "mf:guide")),
            listOf(InlineButton("⚡ حالة المصنع", callbackData = "mf:status"))
        )
        if (isDev) rows += listOf(InlineButton("👑 لوحة المطور", callbackData = "mf:dev"))
        return rows
    }

    private suspend fun checkForceSub(token: String, prefs: BotPreferences, userId: Long, bypass: Boolean = false): Boolean {
        if (!prefs.factoryForceSubEnabled || prefs.factoryForceSubChannel.isBlank()) return true
        val parsed = ChannelParser.parse(prefs.factoryForceSubChannel, prefs.factoryForceSubUrl)
        if (parsed.apiChatId.isBlank()) return true
        val ck = "${parsed.apiChatId}:$userId"
        val now = System.currentTimeMillis()
        if (!bypass) forceSubCache[ck]?.let { (ts, ok) -> if (now - ts < 10_000L) return ok }
        val res = api.getChatMemberStatus(token, parsed.apiChatId, userId)
        val ok = when (res) {
            is ApiResult.Success -> res.data in listOf("creator", "administrator", "member", "restricted")
            is ApiResult.Error -> !(res.message.lowercase().contains("user not found"))
        }
        forceSubCache[ck] = now to ok
        return ok
    }

    private suspend fun sendForceSubGate(token: String, chatId: Long, firstName: String, prefs: BotPreferences) {
        val parsed = ChannelParser.parse(prefs.factoryForceSubChannel, prefs.factoryForceSubUrl)
        val rows = mutableListOf<List<InlineButton>>()
        if (parsed.buttonUrl.isNotBlank()) rows += listOf(InlineButton("📢 اشترك في قناة المصنع", url = parsed.buttonUrl))
        rows += listOf(InlineButton("✅ تحققت من الاشتراك", callbackData = "mf:fs_check"))
        sendPhotoOrText(
            token,
            chatId,
            "🔒 <b>اشتراك إجباري في قناة المصنع</b>\n━━━━━━━━━━━━━━\nأهلاً <b>${esc(firstName)}</b>، اشترك في القناة التالية ثم اضغط <b>تحققت من الاشتراك</b> لفتح المصنع:",
            rows
        )
    }

    private suspend fun sendPhotoOrText(token: String, chatId: Long, text: String, kb: List<List<InlineButton>>? = null) {
        val file = WelcomeAssetHelper.getDefaultBannerFile(context)
        if (file != null && file.exists()) {
            val res = api.sendPhotoWithCache(token, chatId, file, text, keyboard = kb)
            if (res is ApiResult.Success) return
        }
        api.sendMessage(token, chatId, text, keyboard = kb)
    }

    private suspend fun editSmart(token: String, chatId: Long, msgId: Long, isPhoto: Boolean, text: String, kb: List<List<InlineButton>>? = null) {
        val res = if (isPhoto) api.editMessageCaption(token, chatId, msgId, text.take(1024), keyboard = kb)
        else api.editMessageText(token, chatId, msgId, text, keyboard = kb)
        if (res is ApiResult.Error && !res.message.lowercase().contains("not modified")) {
            if (isPhoto) api.editMessageText(token, chatId, msgId, text, keyboard = kb)
            else api.editMessageCaption(token, chatId, msgId, text.take(1024), keyboard = kb)
        }
    }
}
