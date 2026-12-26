package com.example.guardbot.factory.engines

import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryGroupEntity
import com.example.guardbot.factory.data.FactoryItemEntity
import com.example.guardbot.telegram.ApiResult
import com.example.guardbot.telegram.InlineButton
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Engine 1: Isolated Group & Channel Guard Bot (GUARD).
 * Each group inside this child bot has its own locks, welcome, flood, duplicate detection,
 * and admin-only commands (`لوحة`, `تفعيل`, `تعطيل`, `قفل`/`فتح`, `حظر`, `طرد`, `كتم`, `منع`, `اضف رد`, `تغيير الترحيب`).
 */
class ChildGuardEngine {
    // "$botId:$chatId:$userId" -> timestamps
    private val floodHistory = ConcurrentHashMap<String, MutableList<Long>>()
    // "$botId:$chatId:$userId" -> Pair(normalizedText, repeatCount)
    private val dupHistory = ConcurrentHashMap<String, Pair<String, Int>>()
    // "$botId:$chatId:$userId" -> timestamp (20s dedup for new_chat_members + chat_member)
    private val joinDedup = ConcurrentHashMap<String, Long>()
    // "$botId:$chatId" -> (ts, adminIds)
    private val adminCache = ConcurrentHashMap<String, Pair<Long, Set<Long>>>()

    private val linkRegex = Regex("""(https?://|www\.|t\.me/|telegram\.me/|bit\.ly/)""", RegexOption.IGNORE_CASE)
    private val usernameRegex = Regex("""@[A-Za-z0-9_]{4,}""")

    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        update.optJSONObject("callback_query")?.let { cb ->
            handleCallback(cb, bot, ctx)
            return
        }
        update.optJSONObject("chat_member")?.let { cm ->
            handleChatMemberJoin(cm, bot, ctx)
            return
        }
        update.optJSONObject("my_chat_member")?.let { mcm ->
            val chat = mcm.optJSONObject("chat") ?: return
            val chatId = chat.optLong("id")
            val chatType = chat.optString("type")
            val newStatus = mcm.optJSONObject("new_chat_member")?.optString("status").orEmpty()
            if (chatType in listOf("group", "supergroup") && newStatus in listOf("member", "administrator")) {
                val grp = ctx.repo.getOrCreateGroup(bot.botId, chatId, chat.optString("title", "مجموعة"))
                ctx.repo.log(bot.botId, bot.firstName, "INFO", "تم إضافة البوت لمجموعة: ${grp.title}")
                ctx.sendPhotoOrText(
                    bot,
                    chatId,
                    "🛡 <b>أهلاً بكم في بوت الحماية ${ctx.esc(bot.firstName)}</b>\n" +
                        "تم عزل إعدادات هذه المجموعة بالكامل.\n" +
                        "ارفع البوت مشرفاً ثم أرسل <b>تفعيل</b> أو <b>لوحة</b> (للمشرفين فقط).",
                    panelKeyboard(grp)
                )
            }
            return
        }
        val msg = update.optJSONObject("message") ?: return
        handleMessage(msg, bot, ctx)
    }

    private suspend fun handleChatMemberJoin(cm: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        val chat = cm.optJSONObject("chat") ?: return
        val chatType = chat.optString("type")
        if (chatType !in listOf("group", "supergroup")) return
        val oldStatus = cm.optJSONObject("old_chat_member")?.optString("status").orEmpty()
        val newMember = cm.optJSONObject("new_chat_member") ?: return
        val newStatus = newMember.optString("status")
        val isJoin = oldStatus in listOf("left", "kicked") && newStatus in listOf("member", "restricted")
        if (!isJoin) return
        val user = newMember.optJSONObject("user") ?: return
        if (user.optBoolean("is_bot", false)) return
        val grp = ctx.repo.getOrCreateGroup(bot.botId, chat.optLong("id"), chat.optString("title", "مجموعة"))
        if (!grp.isActivated || !grp.welcomeEnabled) return
        sendWelcomeOnce(bot, grp, user, ctx)
    }

    private suspend fun handleMessage(msg: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        val chat = msg.optJSONObject("chat") ?: return
        val from = msg.optJSONObject("from") ?: return
        val chatId = chat.optLong("id")
        val chatType = chat.optString("type")
        val userId = from.optLong("id")
        val firstName = from.optString("first_name", "مستخدم")
        val username = from.optString("username", "")
        val messageId = msg.optLong("message_id")
        val text = (msg.optString("text").ifBlank { msg.optString("caption") }).trim()

        if (chatType == "private") {
            ctx.repo.recordSubscriber(bot.botId, userId, firstName, username)
            if (!ctx.checkForceSub(bot, userId)) {
                ctx.sendForceSubGate(bot, chatId, firstName)
                return
            }
            if (text.startsWith("/start") || text == "مساعدة" || text == "الاوامر" || text == "الأوامر") {
                val addUrl = if (bot.username.isNotBlank()) "https://t.me/${bot.username}?startgroup=true" else ""
                val rows = mutableListOf<List<InlineButton>>()
                if (addUrl.isNotBlank()) rows += listOf(InlineButton("➕ أضفني لمجموعتك", url = addUrl))
                rows += listOf(
                    InlineButton("📋 الأوامر", callbackData = "cg:help"),
                    InlineButton("📊 مجموعاتي", callbackData = "cg:groups")
                )
                if (ctx.isOwner(bot, userId)) {
                    rows += listOf(InlineButton("📢 إذاعة", callbackData = "cg:bc"), InlineButton("📈 إحصائيات", callbackData = "cg:stats"))
                }
                ctx.sendPhotoOrText(
                    bot,
                    chatId,
                    buildString {
                        appendLine("🛡 <b>${ctx.esc(bot.firstName)}</b>")
                        appendLine("━━━━━━━━━━━━━━━━━━━━")
                        appendLine(ctx.formatWelcome(bot, userId, firstName, username))
                        appendLine()
                        append("• تحكم كامل خاص بكل مجموعة معزولة\n• أوامر المشرفين فقط مع منع التكرار والفلود والترحيب بالصورة.")
                    },
                    rows
                )
                return
            }
            val pKey = "${bot.botId}:$userId"
            if (ctx.pendingStates[pKey] == "BC" && ctx.isOwner(bot, userId) && text.isNotBlank()) {
                ctx.pendingStates.remove(pKey)
                val (sent, total) = ctx.broadcastToAll(bot, text)
                ctx.api.sendMessage(bot.token, chatId, "✅ تمت الإذاعة إلى <b>$sent</b> من <b>$total</b> مشترك.")
                ctx.repo.log(bot.botId, bot.firstName, "ACTION", "إذاعة: $sent/$total")
                return
            }
            return
        }

        if (chatType !in listOf("group", "supergroup")) return
        val grp = ctx.repo.getOrCreateGroup(bot.botId, chatId, chat.optString("title", "مجموعة"))

        // Welcome new_chat_members
        msg.optJSONArray("new_chat_members")?.let { arr ->
            if (grp.isActivated && grp.welcomeEnabled) {
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    if (m.optBoolean("is_bot", false)) continue
                    sendWelcomeOnce(bot, grp, m, ctx)
                }
            }
            return
        }

        val isAdmin = ctx.isOwner(bot, userId) || isChatAdmin(bot, chatId, userId, ctx)

        // Admin-only commands
        if (isAdmin && text.isNotBlank()) {
            if (handleAdminCommand(text, msg, bot, grp, userId, messageId, ctx)) return
        }

        // Enforce protection locks for regular members
        if (!grp.isActivated || isAdmin) return

        // Anti-duplicate spam
        if (grp.antiDuplicate && text.length >= 6) {
            val norm = text.lowercase().replace(Regex("\\s+"), " ")
            val dk = "${bot.botId}:$chatId:$userId"
            val prev = dupHistory[dk]
            val count = if (prev != null && prev.first == norm) prev.second + 1 else 1
            dupHistory[dk] = norm to count
            if (count >= 3) {
                deleteAndLog(bot, grp, chatId, messageId, "منع تكرار الرسائل من $firstName", ctx)
                return
            }
        }

        // Anti-flood
        if (grp.antiFlood) {
            val fk = "${bot.botId}:$chatId:$userId"
            val now = System.currentTimeMillis()
            val list = floodHistory.getOrPut(fk) { mutableListOf() }
            val isFlood = synchronized(list) {
                list.removeAll { now - it > 5_000L }
                list.add(now)
                list.size >= 6
            }
            if (isFlood) {
                deleteAndLog(bot, grp, chatId, messageId, "منع الفلود (إغراق رسائل) من $firstName", ctx)
                return
            }
        }

        val hasForward = msg.has("forward_date") || msg.has("forward_origin")
        if (grp.lockForward && hasForward) {
            deleteAndLog(bot, grp, chatId, messageId, "حذف توجيه من $firstName", ctx)
            return
        }
        val hasMedia = msg.has("photo") || msg.has("video") || msg.has("document") || msg.has("audio") || msg.has("voice")
        if (grp.lockMedia && hasMedia) {
            deleteAndLog(bot, grp, chatId, messageId, "حذف وسائط من $firstName", ctx)
            return
        }
        if (grp.lockStickers && (msg.has("sticker") || msg.has("animation"))) {
            deleteAndLog(bot, grp, chatId, messageId, "حذف ملصق/متحركة من $firstName", ctx)
            return
        }
        if (grp.lockLinks && linkRegex.containsMatchIn(text)) {
            deleteAndLog(bot, grp, chatId, messageId, "حذف رابط ممنوع من $firstName", ctx)
            return
        }
        if (grp.lockUsernames && usernameRegex.containsMatchIn(text)) {
            deleteAndLog(bot, grp, chatId, messageId, "حذف معرف ممنوع من $firstName", ctx)
            return
        }

        if (text.isNotBlank()) {
            val lower = text.lowercase()
            val banned = ctx.repo.getItems(bot.botId, "BANNED")
            if (banned.any { lower.contains(it.keyText.lowercase()) }) {
                deleteAndLog(bot, grp, chatId, messageId, "حذف كلمة ممنوعة من $firstName", ctx)
                return
            }
            val replies = ctx.repo.getItems(bot.botId, "REPLY")
            replies.firstOrNull { it.keyText.equals(text, ignoreCase = true) }?.let { r ->
                ctx.api.sendMessage(bot.token, chatId, ctx.esc(r.body), replyToMessageId = messageId)
            }
        }
    }

    private suspend fun handleAdminCommand(
        text: String,
        msg: JSONObject,
        bot: FactoryBotEntity,
        grp: FactoryGroupEntity,
        userId: Long,
        messageId: Long,
        ctx: ChildBotContext
    ): Boolean {
        val chatId = grp.chatId
        val replyUser = msg.optJSONObject("reply_to_message")?.optJSONObject("from")
        when {
            text == "تفعيل" || text == "/activate" -> {
                val updated = grp.copy(isActivated = true)
                ctx.repo.saveGroup(updated)
                ctx.sendPhotoOrText(bot, chatId, "✅ <b>تم تفعيل الحماية في ${ctx.esc(grp.title)}</b>", panelKeyboard(updated), messageId)
                return true
            }
            text == "تعطيل" || text == "/deactivate" -> {
                val updated = grp.copy(isActivated = false)
                ctx.repo.saveGroup(updated)
                ctx.api.sendMessage(bot.token, chatId, "⏸ <b>تم تعطيل الحماية مؤقتاً في ${ctx.esc(grp.title)}</b>", replyToMessageId = messageId, keyboard = panelKeyboard(updated))
                return true
            }
            text == "لوحة" || text == "الاعدادات" || text == "الإعدادات" || text == "/panel" -> {
                ctx.sendPhotoOrText(bot, chatId, panelCaption(grp), panelKeyboard(grp), messageId)
                return true
            }
            text == "تحديث" -> {
                adminCache.remove("${bot.botId}:$chatId")
                ctx.api.sendMessage(bot.token, chatId, "🔄 تم تحديث قائمة المشرفين بنجاح.", replyToMessageId = messageId)
                return true
            }
            text.startsWith("قفل ") || text.startsWith("فتح ") -> {
                val lock = text.startsWith("قفل ")
                val target = text.substringAfter(" ").trim()
                val updated = when (target) {
                    "الروابط", "روابط" -> grp.copy(lockLinks = lock)
                    "المعرفات", "معرفات" -> grp.copy(lockUsernames = lock)
                    "التوجيه", "توجيه" -> grp.copy(lockForward = lock)
                    "الوسائط", "وسائط", "الصور" -> grp.copy(lockMedia = lock)
                    "الملصقات", "ملصقات" -> grp.copy(lockStickers = lock)
                    "الفلود", "فلود" -> grp.copy(antiFlood = lock)
                    "التكرار", "تكرار" -> grp.copy(antiDuplicate = lock)
                    "الترحيب", "ترحيب" -> grp.copy(welcomeEnabled = lock)
                    "الدردشة", "الشات" -> {
                        ctx.api.setChatAllPermissions(bot.token, chatId, !lock)
                        ctx.api.sendMessage(bot.token, chatId, if (lock) "🔒 تم قفل الدردشة للجميع." else "🔓 تم فتح الدردشة للجميع.", replyToMessageId = messageId)
                        return true
                    }
                    else -> return false
                }
                ctx.repo.saveGroup(updated)
                val state = if (lock) "🔒 تم قفل" else "🔓 تم فتح"
                ctx.api.sendMessage(bot.token, chatId, "$state <b>${ctx.esc(target)}</b> بنجاح.", replyToMessageId = messageId)
                return true
            }
            text == "حظر" && replyUser != null -> {
                val targetId = replyUser.optLong("id")
                val res = ctx.api.banChatMember(bot.token, chatId, targetId)
                val out = if (res is ApiResult.Success) "⛔ تم حظر <b>${ctx.esc(replyUser.optString("first_name"))}</b>." else "⚠️ تعذر الحظر: ${(res as ApiResult.Error).message}"
                ctx.api.sendMessage(bot.token, chatId, out, replyToMessageId = messageId)
                ctx.repo.incrementBotActions(bot.botId)
                return true
            }
            text == "طرد" && replyUser != null -> {
                val targetId = replyUser.optLong("id")
                ctx.api.banChatMember(bot.token, chatId, targetId)
                ctx.api.unbanChatMember(bot.token, chatId, targetId)
                ctx.api.sendMessage(bot.token, chatId, "👢 تم طرد <b>${ctx.esc(replyUser.optString("first_name"))}</b>.", replyToMessageId = messageId)
                ctx.repo.incrementBotActions(bot.botId)
                return true
            }
            text == "كتم" && replyUser != null -> {
                ctx.api.restrictChatMember(bot.token, chatId, replyUser.optLong("id"), false)
                ctx.api.sendMessage(bot.token, chatId, "🔇 تم كتم <b>${ctx.esc(replyUser.optString("first_name"))}</b>.", replyToMessageId = messageId)
                ctx.repo.incrementBotActions(bot.botId)
                return true
            }
            text == "الغاء الكتم" || text == "فك الكتم" -> {
                if (replyUser != null) {
                    ctx.api.restrictChatMember(bot.token, chatId, replyUser.optLong("id"), true)
                    ctx.api.sendMessage(bot.token, chatId, "🔊 تم فك الكتم عن <b>${ctx.esc(replyUser.optString("first_name"))}</b>.", replyToMessageId = messageId)
                    return true
                }
            }
            text.startsWith("منع ") -> {
                val word = text.removePrefix("منع ").trim()
                if (word.isNotBlank()) {
                    ctx.repo.addItem(FactoryItemEntity(botId = bot.botId, kind = "BANNED", keyText = word))
                    ctx.api.sendMessage(bot.token, chatId, "🚫 تم منع الكلمة: <code>${ctx.esc(word)}</code>", replyToMessageId = messageId)
                    return true
                }
            }
            text.startsWith("تغيير الترحيب ") -> {
                val newWelcome = text.removePrefix("تغيير الترحيب ").trim()
                if (newWelcome.isNotBlank()) {
                    ctx.repo.saveGroup(grp.copy(welcomeText = newWelcome, welcomeEnabled = true))
                    ctx.api.sendMessage(bot.token, chatId, "✅ تم تحديث رسالة الترحيب للمجموعة بنجاح.", replyToMessageId = messageId)
                    return true
                }
            }
            text.startsWith("اضف رد ") && text.contains("=>") -> {
                val k = text.removePrefix("اضف رد ").substringBefore("=>").trim()
                val v = text.substringAfter("=>").trim()
                if (k.isNotBlank() && v.isNotBlank()) {
                    ctx.repo.addItem(FactoryItemEntity(botId = bot.botId, kind = "REPLY", keyText = k, body = v))
                    ctx.api.sendMessage(bot.token, chatId, "✅ تم إضافة رد مخصص للكلمة: <b>${ctx.esc(k)}</b>", replyToMessageId = messageId)
                    return true
                }
            }
            text == "الاوامر" || text == "الأوامر" -> {
                ctx.api.sendMessage(bot.token, chatId, commandsHelp(), replyToMessageId = messageId)
                return true
            }
        }
        return false
    }

    private suspend fun handleCallback(cb: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        val cbId = cb.optString("id")
        val data = cb.optString("data")
        val from = cb.optJSONObject("from") ?: return
        val userId = from.optLong("id")
        val msg = cb.optJSONObject("message") ?: return
        val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
        val messageId = msg.optLong("message_id")
        val isPhoto = msg.has("photo")

        if (data == "fs:check") {
            ctx.invalidateForceSub(bot.botId, userId)
            val ok = ctx.checkForceSub(bot, userId, bypassCache = true)
            if (!ok) {
                ctx.api.answerCallbackQuery(bot.token, cbId, "⚠️ لم تشترك في القناة بعد!", showAlert = true)
                return
            }
            ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم التحقق بنجاح!")
            ctx.editSmart(bot, chatId, messageId, isPhoto, "✅ أهلاً بك! أرسل /start لبدء استخدام البوت.")
            return
        }

        if (data == "cg:help") {
            ctx.api.answerCallbackQuery(bot.token, cbId)
            ctx.editSmart(bot, chatId, messageId, isPhoto, commandsHelp(), listOf(listOf(InlineButton("🔙 رجوع", callbackData = "cg:home"))))
            return
        }
        if (data == "cg:home") {
            ctx.api.answerCallbackQuery(bot.token, cbId)
            val rows = mutableListOf<List<InlineButton>>()
            if (bot.username.isNotBlank()) rows += listOf(InlineButton("➕ أضفني لمجموعتك", url = "https://t.me/${bot.username}?startgroup=true"))
            rows += listOf(InlineButton("📋 الأوامر", callbackData = "cg:help"), InlineButton("📊 مجموعاتي", callbackData = "cg:groups"))
            ctx.editSmart(bot, chatId, messageId, isPhoto, "🛡 <b>${ctx.esc(bot.firstName)}</b>\nاختر من الأزرار بالأسفل:", rows)
            return
        }
        if (data == "cg:groups") {
            ctx.api.answerCallbackQuery(bot.token, cbId)
            val groups = ctx.repo.getGroups(bot.botId)
            val body = if (groups.isEmpty()) "📭 لا توجد مجموعات مضافة بعد." else buildString {
                appendLine("📊 <b>المجموعات المربوطة (${groups.size}):</b>")
                groups.take(15).forEach { g ->
                    appendLine("${if (g.isActivated) "🟢" else "🔴"} ${ctx.esc(g.title)} — مخالفات: ${g.totalBlocked}")
                }
            }
            ctx.editSmart(bot, chatId, messageId, isPhoto, body, listOf(listOf(InlineButton("🔙 رجوع", callbackData = "cg:home"))))
            return
        }
        if (data == "cg:stats" && ctx.isOwner(bot, userId)) {
            val groups = ctx.repo.getGroups(bot.botId).size
            val subs = ctx.repo.countSubscribers(bot.botId)
            ctx.api.answerCallbackQuery(bot.token, cbId, "المجموعات: $groups | المشتركين: $subs", showAlert = true)
            return
        }
        if (data == "cg:bc" && ctx.isOwner(bot, userId)) {
            ctx.pendingStates["${bot.botId}:$userId"] = "BC"
            ctx.api.answerCallbackQuery(bot.token, cbId)
            ctx.api.sendMessage(bot.token, chatId, "📢 أرسل الآن نص الرسالة التي تريد إذاعتها لجميع المشتركين:")
            return
        }

        if (data.startsWith("cg:t:")) {
            if (!ctx.isOwner(bot, userId) && !isChatAdmin(bot, chatId, userId, ctx)) {
                ctx.api.answerCallbackQuery(bot.token, cbId, "⛔ للمشرفين والمدير فقط!", showAlert = true)
                return
            }
            val field = data.removePrefix("cg:t:")
            val grp = ctx.repo.getOrCreateGroup(bot.botId, chatId, msg.optJSONObject("chat")?.optString("title", "مجموعة").orEmpty())
            val updated = when (field) {
                "active" -> grp.copy(isActivated = !grp.isActivated)
                "links" -> grp.copy(lockLinks = !grp.lockLinks)
                "users" -> grp.copy(lockUsernames = !grp.lockUsernames)
                "fwd" -> grp.copy(lockForward = !grp.lockForward)
                "media" -> grp.copy(lockMedia = !grp.lockMedia)
                "sticker" -> grp.copy(lockStickers = !grp.lockStickers)
                "flood" -> grp.copy(antiFlood = !grp.antiFlood)
                "dup" -> grp.copy(antiDuplicate = !grp.antiDuplicate)
                "welcome" -> grp.copy(welcomeEnabled = !grp.welcomeEnabled)
                else -> grp
            }
            ctx.repo.saveGroup(updated)
            ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم تحديث الإعداد")
            ctx.editSmart(bot, chatId, messageId, isPhoto, panelCaption(updated), panelKeyboard(updated))
        }
    }

    private suspend fun sendWelcomeOnce(bot: FactoryBotEntity, grp: FactoryGroupEntity, user: JSONObject, ctx: ChildBotContext) {
        val uid = user.optLong("id")
        val dk = "${bot.botId}:${grp.chatId}:$uid"
        val now = System.currentTimeMillis()
        val prev = joinDedup[dk]
        if (prev != null && now - prev < 20_000L) return
        joinDedup[dk] = now
        val firstName = user.optString("first_name", "عضو")
        val username = user.optString("username", "")
        val safe = ctx.esc(grp.welcomeText)
            .replace("{mention}", ctx.mention(uid, firstName))
            .replace("{name}", ctx.esc(firstName))
            .replace("{username}", if (username.isNotBlank()) "@$username" else "بدون معرف")
            .replace("{group}", ctx.esc(grp.title))
        ctx.sendPhotoOrText(bot, grp.chatId, safe)
    }

    private suspend fun deleteAndLog(bot: FactoryBotEntity, grp: FactoryGroupEntity, chatId: Long, messageId: Long, reason: String, ctx: ChildBotContext) {
        ctx.api.deleteMessage(bot.token, chatId, messageId)
        ctx.repo.incrementGroupBlocked(bot.botId, chatId)
        ctx.repo.incrementBotActions(bot.botId)
        ctx.repo.log(bot.botId, bot.firstName, "ACTION", "[${grp.title}] $reason")
    }

    private suspend fun isChatAdmin(bot: FactoryBotEntity, chatId: Long, userId: Long, ctx: ChildBotContext): Boolean {
        val ck = "${bot.botId}:$chatId"
        val now = System.currentTimeMillis()
        adminCache[ck]?.let { (ts, ids) ->
            if (now - ts < 45_000L) return userId in ids
        }
        val res = ctx.api.getChatAdministrators(bot.token, chatId)
        if (res is ApiResult.Success) {
            val ids = mutableSetOf<Long>()
            for (i in 0 until res.data.length()) {
                res.data.optJSONObject(i)?.optJSONObject("user")?.optLong("id")?.let { ids.add(it) }
            }
            adminCache[ck] = now to ids
            return userId in ids
        }
        return false
    }

    private fun panelCaption(grp: FactoryGroupEntity): String = buildString {
        appendLine("🛡 <b>لوحة تحكم: ${grp.title}</b>")
        appendLine("الحالة: ${if (grp.isActivated) "🟢 الحماية مفعلة" else "🔴 الحماية معطلة"}")
        appendLine("المخالفات الممنوعة: <b>${grp.totalBlocked}</b>")
        append("اضغط الأزرار للتفعيل أو التعطيل الفوري:")
    }

    private fun panelKeyboard(grp: FactoryGroupEntity): List<List<InlineButton>> {
        fun mark(on: Boolean) = if (on) "✅" else "❌"
        return listOf(
            listOf(InlineButton(if (grp.isActivated) "🔴 تعطيل الحماية" else "🟢 تفعيل الحماية", callbackData = "cg:t:active")),
            listOf(
                InlineButton("${mark(grp.lockLinks)} الروابط", callbackData = "cg:t:links"),
                InlineButton("${mark(grp.lockUsernames)} المعرفات", callbackData = "cg:t:users")
            ),
            listOf(
                InlineButton("${mark(grp.lockForward)} التوجيه", callbackData = "cg:t:fwd"),
                InlineButton("${mark(grp.lockMedia)} الوسائط", callbackData = "cg:t:media")
            ),
            listOf(
                InlineButton("${mark(grp.lockStickers)} الملصقات", callbackData = "cg:t:sticker"),
                InlineButton("${mark(grp.antiFlood)} الفلود", callbackData = "cg:t:flood")
            ),
            listOf(
                InlineButton("${mark(grp.antiDuplicate)} التكرار", callbackData = "cg:t:dup"),
                InlineButton("${mark(grp.welcomeEnabled)} الترحيب", callbackData = "cg:t:welcome")
            )
        )
    }

    private fun commandsHelp(): String = """
        📋 <b>أوامر بوت الحماية (للمشرفين والمدير فقط)</b>
        ━━━━━━━━━━━━━━━━━━━━
        • <b>تفعيل</b> / <b>تعطيل</b> — تشغيل أو إيقاف الحماية في المجموعة
        • <b>لوحة</b> — فتح لوحة الأزرار التفاعلية
        • <b>قفل</b> / <b>فتح</b> + (الروابط / المعرفات / التوجيه / الوسائط / الملصقات / الفلود / التكرار / الترحيب / الدردشة)
        • <b>حظر</b> / <b>طرد</b> / <b>كتم</b> / <b>فك الكتم</b> (بالرد على العضو)
        • <b>منع</b> + كلمة — إضافة كلمة ممنوعة
        • <b>اضف رد</b> الكلمة => الرد
        • <b>تغيير الترحيب</b> النص (يدعم {mention} {name} {group})
        • <b>تحديث</b> — تحديث صلاحيات المشرفين
    """.trimIndent()
}
