package com.example.guardbot.factory.engines

import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryContestEntity
import com.example.guardbot.telegram.InlineButton
import org.json.JSONObject

/**
 * Engine 5: Force-Subscribe & Broadcast Bot (FORCE_BROADCAST).
 */
class ForceBroadcastEngine {
    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        update.optJSONObject("callback_query")?.let { cb ->
            val cbId = cb.optString("id")
            val data = cb.optString("data")
            val uid = cb.optJSONObject("from")?.optLong("id") ?: return
            val msg = cb.optJSONObject("message") ?: return
            val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
            when (data) {
                "fs:check" -> {
                    ctx.invalidateForceSub(bot.botId, uid)
                    if (!ctx.checkForceSub(bot, uid, true)) {
                        ctx.api.answerCallbackQuery(bot.token, cbId, "⚠️ لم تشترك بعد!", showAlert = true)
                        return
                    }
                    ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم تفعيل اشتراكك بنجاح!")
                    ctx.editSmart(bot, chatId, msg.optLong("message_id"), msg.has("photo"), "✅ أهلاً بك! أنت الآن مشترك ومسجل في <b>${ctx.esc(bot.firstName)}</b>.")
                }
                "bc:stats" -> {
                    val count = ctx.repo.countSubscribers(bot.botId)
                    ctx.api.answerCallbackQuery(bot.token, cbId, "عدد المشتركين الحقيقيين: $count", showAlert = true)
                }
                "bc:send" -> {
                    if (!ctx.isOwner(bot, uid)) return
                    ctx.pendingStates["${bot.botId}:$uid"] = "BC"
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.api.sendMessage(bot.token, chatId, "📢 أرسل الآن الرسالة (نص أو صورة) لإذاعتها لجميع المشتركين:")
                }
            }
            return
        }

        val msg = update.optJSONObject("message") ?: return
        val chat = msg.optJSONObject("chat") ?: return
        if (chat.optString("type") != "private") return
        val from = msg.optJSONObject("from") ?: return
        val uid = from.optLong("id")
        val chatId = chat.optLong("id")
        val firstName = from.optString("first_name", "عضو")
        val username = from.optString("username", "")
        val text = (msg.optString("text").ifBlank { msg.optString("caption") }).trim()

        ctx.repo.recordSubscriber(bot.botId, uid, firstName, username)

        val pKey = "${bot.botId}:$uid"
        if (ctx.isOwner(bot, uid) && ctx.pendingStates[pKey] == "BC") {
            ctx.pendingStates.remove(pKey)
            val media = ctx.extractMedia(msg)
            val subs = ctx.repo.getSubscribers(bot.botId).filter { !it.isBlocked }
            var sent = 0
            subs.forEach { s ->
                val res = if (media != null) {
                    ctx.api.sendMediaByFileId(bot.token, s.userId, media.first, media.second, ctx.esc(text))
                } else {
                    ctx.api.sendMessage(bot.token, s.userId, "📢 <b>إذاعة من ${ctx.esc(bot.firstName)}</b>\n━━━━━━━━━━━━━━\n${ctx.esc(text)}")
                }
                if (res is com.example.guardbot.telegram.ApiResult.Success) sent++
            }
            ctx.api.sendMessage(bot.token, chatId, "✅ تمت الإذاعة بنجاح إلى <b>$sent</b> من <b>${subs.size}</b> مشترك.")
            ctx.repo.incrementBotActions(bot.botId)
            ctx.repo.log(bot.botId, bot.firstName, "ACTION", "إذاعة شاملة: $sent/${subs.size}")
            return
        }

        if (!ctx.checkForceSub(bot, uid)) {
            ctx.sendForceSubGate(bot, chatId, firstName)
            return
        }

        val count = ctx.repo.countSubscribers(bot.botId)
        val rows = if (ctx.isOwner(bot, uid)) {
            listOf(listOf(InlineButton("📢 بدء إذاعة", callbackData = "bc:send"), InlineButton("📊 الإحصائيات", callbackData = "bc:stats")))
        } else null
        ctx.sendPhotoOrText(
            bot,
            chatId,
            buildString {
                appendLine("📡 <b>${ctx.esc(bot.firstName)}</b>")
                appendLine("━━━━━━━━━━━━━━━━")
                appendLine(ctx.formatWelcome(bot, uid, firstName, username))
                if (ctx.isOwner(bot, uid)) {
                    append("\n\n👥 المشتركين المسجلين: <b>$count</b>")
                }
            },
            rows
        )
    }
}

/**
 * Engine 6: Referral & Points Growth Bot (REFERRAL).
 * Deep links `/start ref_<userId>`, real unique-join points crediting, and live leaderboard.
 */
class ReferralEngine {
    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        update.optJSONObject("callback_query")?.let { cb ->
            val cbId = cb.optString("id")
            val data = cb.optString("data")
            val from = cb.optJSONObject("from") ?: return
            val uid = from.optLong("id")
            val msg = cb.optJSONObject("message") ?: return
            val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
            val messageId = msg.optLong("message_id")
            if (data == "fs:check") {
                ctx.invalidateForceSub(bot.botId, uid)
                if (!ctx.checkForceSub(bot, uid, true)) {
                    ctx.api.answerCallbackQuery(bot.token, cbId, "⚠️ اشترك في القناة أولاً!", showAlert = true)
                    return
                }
                ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم التحقق!")
                sendDashboard(bot, chatId, uid, from.optString("first_name", "عضو"), "", ctx)
                return
            }
            when (data) {
                "ref:link" -> {
                    val link = "https://t.me/${bot.username}?start=ref_$uid"
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(
                        bot,
                        chatId,
                        messageId,
                        msg.has("photo"),
                        "🔗 <b>رابط الدعوة الخاص بك:</b>\n<code>$link</code>\n\nشارك الرابط مع أصدقائك؛ ستحصل على <b>نقطة حقيقية</b> عن كل عضو جديد ينضم عبر رابطك!",
                        listOf(listOf(InlineButton("🔙 رجوع", callbackData = "ref:home")))
                    )
                }
                "ref:top" -> {
                    val top = ctx.repo.getTopSubscribers(bot.botId)
                    val body = buildString {
                        appendLine("🏆 <b>قائمة المتصدرين (أعلى 10):</b>")
                        appendLine("━━━━━━━━━━━━━━━━")
                        if (top.isEmpty()) append("لا يوجد بيانات بعد.")
                        top.forEachIndexed { idx, s ->
                            val medal = when (idx) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${idx + 1}." }
                            appendLine("$medal ${ctx.esc(s.firstName)} — <b>${s.points}</b> نقطة")
                        }
                    }
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(bot, chatId, messageId, msg.has("photo"), body, listOf(listOf(InlineButton("🔙 رجوع", callbackData = "ref:home"))))
                }
                "ref:home" -> {
                    val sub = ctx.repo.getSubscriber(bot.botId, uid)
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(
                        bot,
                        chatId,
                        messageId,
                        msg.has("photo"),
                        "🤝 <b>${ctx.esc(bot.firstName)}</b>\nنقاطك الحالية: <b>${sub?.points ?: 0}</b>",
                        referralKeyboard(ctx.isOwner(bot, uid))
                    )
                }
                "ref:bc" -> {
                    if (!ctx.isOwner(bot, uid)) return
                    ctx.pendingStates["${bot.botId}:$uid"] = "BC"
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.api.sendMessage(bot.token, chatId, "📢 أرسل نص الإذاعة الآن:")
                }
            }
            return
        }

        val msg = update.optJSONObject("message") ?: return
        val chat = msg.optJSONObject("chat") ?: return
        if (chat.optString("type") != "private") return
        val from = msg.optJSONObject("from") ?: return
        val uid = from.optLong("id")
        val chatId = chat.optLong("id")
        val firstName = from.optString("first_name", "عضو")
        val username = from.optString("username", "")
        val text = msg.optString("text").trim()

        val refId = if (text.startsWith("/start ref_")) text.removePrefix("/start ref_").trim().toLongOrNull() ?: 0L else 0L
        val (_, isNew) = ctx.repo.recordSubscriber(bot.botId, uid, firstName, username, refId)
        if (isNew && refId != 0L && refId != uid) {
            ctx.api.sendMessage(bot.token, refId, "🎉 انضم عضو جديد (<b>${ctx.esc(firstName)}</b>) عبر رابط دعوتك!\n+1 نقطة أُضيفت لحسابك.")
            ctx.repo.incrementBotActions(bot.botId)
        }

        val pKey = "${bot.botId}:$uid"
        if (ctx.isOwner(bot, uid) && ctx.pendingStates[pKey] == "BC" && text.isNotBlank()) {
            ctx.pendingStates.remove(pKey)
            val (sent, total) = ctx.broadcastToAll(bot, text)
            ctx.api.sendMessage(bot.token, chatId, "✅ تمت الإذاعة إلى <b>$sent</b> من <b>$total</b>.")
            return
        }

        if (!ctx.checkForceSub(bot, uid)) {
            ctx.sendForceSubGate(bot, chatId, firstName)
            return
        }
        sendDashboard(bot, chatId, uid, firstName, username, ctx)
    }

    private suspend fun sendDashboard(
        bot: FactoryBotEntity,
        chatId: Long,
        userId: Long,
        firstName: String,
        username: String,
        ctx: ChildBotContext
    ) {
        val sub = ctx.repo.getSubscriber(bot.botId, userId)
        ctx.sendPhotoOrText(
            bot,
            chatId,
            "🤝 <b>${ctx.esc(bot.firstName)}</b>\n━━━━━━━━━━━━━━━━\n" +
                "${ctx.formatWelcome(bot, userId, firstName, username)}\n\n" +
                "💰 رصيد نقاطك: <b>${sub?.points ?: 0}</b> نقطة",
            referralKeyboard(ctx.isOwner(bot, userId))
        )
    }

    private fun referralKeyboard(isOwner: Boolean): List<List<InlineButton>> {
        val rows = mutableListOf(
            listOf(InlineButton("🔗 رابط الدعوة", callbackData = "ref:link"), InlineButton("🏆 المتصدرين", callbackData = "ref:top"))
        )
        if (isOwner) rows += listOf(InlineButton("📢 إذاعة للمشتركين", callbackData = "ref:bc"))
        return rows
    }
}

/**
 * Engine 7: Real Contests & Giveaways Bot (CONTEST).
 */
class ContestEngine {
    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        update.optJSONObject("callback_query")?.let { cb ->
            val cbId = cb.optString("id")
            val data = cb.optString("data")
            val from = cb.optJSONObject("from") ?: return
            val uid = from.optLong("id")
            val firstName = from.optString("first_name", "عضو")
            val msg = cb.optJSONObject("message") ?: return
            val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
            val messageId = msg.optLong("message_id")
            if (data == "fs:check") {
                ctx.invalidateForceSub(bot.botId, uid)
                if (!ctx.checkForceSub(bot, uid, true)) {
                    ctx.api.answerCallbackQuery(bot.token, cbId, "⚠️ اشترك في القناة أولاً!", showAlert = true)
                    return
                }
                ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم التحقق! اضغط مشاركة الآن.")
                return
            }
            when {
                data.startsWith("cnt:join:") -> {
                    val cid = data.removePrefix("cnt:join:").toLongOrNull() ?: return
                    if (!ctx.checkForceSub(bot, uid)) {
                        ctx.api.answerCallbackQuery(bot.token, cbId, "🔒 اشترك في القناة المطلوبة أولاً للمشاركة!", showAlert = true)
                        return
                    }
                    val contest = ctx.repo.getContest(cid) ?: return
                    if (!contest.isActive) {
                        ctx.api.answerCallbackQuery(bot.token, cbId, "انتهت هذه المسابقة.", showAlert = true)
                        return
                    }
                    val list = contest.participantIds().toMutableList()
                    if (uid in list) {
                        ctx.api.answerCallbackQuery(bot.token, cbId, "أنت مشارك بالفعل! عدد المشاركين: ${list.size}", showAlert = true)
                        return
                    }
                    list.add(uid)
                    val updated = contest.copy(participantIdsCsv = list.joinToString(","))
                    ctx.repo.saveContest(updated)
                    ctx.repo.recordSubscriber(bot.botId, uid, firstName, from.optString("username"))
                    ctx.repo.incrementBotActions(bot.botId)
                    ctx.api.answerCallbackQuery(bot.token, cbId, "🎉 تم تسجيل مشاركتك بنجاح!")
                    ctx.editSmart(bot, chatId, messageId, msg.has("photo"), contestCard(updated), contestKeyboard(updated, ctx.isOwner(bot, uid)))
                }
                data.startsWith("cnt:draw:") -> {
                    if (!ctx.isOwner(bot, uid)) {
                        ctx.api.answerCallbackQuery(bot.token, cbId, "⛔ للمالك فقط", showAlert = true)
                        return
                    }
                    val cid = data.removePrefix("cnt:draw:").toLongOrNull() ?: return
                    val contest = ctx.repo.getContest(cid) ?: return
                    val ids = contest.participantIds()
                    if (ids.isEmpty()) {
                        ctx.api.answerCallbackQuery(bot.token, cbId, "لا يوجد مشاركون بعد!", showAlert = true)
                        return
                    }
                    val winners = ids.shuffled().take(contest.winnerCount.coerceAtLeast(1))
                    ctx.repo.saveContest(contest.copy(isActive = false))
                    val text = buildString {
                        appendLine("🏆 <b>نتائج سحب: ${ctx.esc(contest.title)}</b>")
                        appendLine("🎁 الجائزة: <b>${ctx.esc(contest.prize)}</b>")
                        appendLine("👥 إجمالي المشاركين: ${ids.size}")
                        appendLine("━━━━━━━━━━━━━━━━")
                        winners.forEachIndexed { idx, wId ->
                            val sub = ctx.repo.getSubscriber(bot.botId, wId)
                            appendLine("${idx + 1}. ${ctx.mention(wId, sub?.firstName?.ifBlank { "فائز" } ?: "فائز")} (<code>$wId</code>)")
                        }
                    }
                    ctx.api.answerCallbackQuery(bot.token, cbId, "🎉 تم السحب العشوائي!")
                    ctx.editSmart(bot, chatId, messageId, msg.has("photo"), text)
                    ctx.repo.log(bot.botId, bot.firstName, "ACTION", "تم سحب فائزي مسابقة: ${contest.title}")
                }
            }
            return
        }

        val msg = update.optJSONObject("message") ?: return
        val chat = msg.optJSONObject("chat") ?: return
        val from = msg.optJSONObject("from") ?: return
        val uid = from.optLong("id")
        val chatId = chat.optLong("id")
        val firstName = from.optString("first_name", "عضو")
        val text = msg.optString("text").trim()

        ctx.repo.recordSubscriber(bot.botId, uid, firstName, from.optString("username"))

        if (ctx.isOwner(bot, uid) && text.startsWith("انشاء سحب ") && text.contains("|")) {
            val parts = text.removePrefix("انشاء سحب ").split("|").map { it.trim() }
            val title = parts.getOrNull(0).orEmpty()
            val prize = parts.getOrNull(1).orEmpty().ifBlank { "جائزة مميزة" }
            val winners = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 20) ?: 1
            if (title.isNotBlank()) {
                val id = ctx.repo.saveContest(FactoryContestEntity(botId = bot.botId, title = title, prize = prize, winnerCount = winners))
                val contest = ctx.repo.getContest(id)!!
                ctx.sendPhotoOrText(bot, chatId, contestCard(contest), contestKeyboard(contest, true))
                ctx.repo.incrementBotActions(bot.botId)
                return
            }
        }

        if (!ctx.checkForceSub(bot, uid)) {
            ctx.sendForceSubGate(bot, chatId, firstName)
            return
        }

        val active = ctx.repo.getContests(bot.botId).filter { it.isActive }
        if (active.isNotEmpty() && text == "/start") {
            val latest = active.first()
            ctx.sendPhotoOrText(bot, chatId, contestCard(latest), contestKeyboard(latest, ctx.isOwner(bot, uid)))
            return
        }
        val help = if (ctx.isOwner(bot, uid)) {
            "\n\n⚙️ لإنشاء سحب جديد أرسل:\n<code>انشاء سحب عنوان السحب | الجائزة | عدد الفائزين</code>"
        } else "\n\nلا توجد سحوبات نشطة حالياً."
        ctx.sendPhotoOrText(bot, chatId, "📊 <b>${ctx.esc(bot.firstName)}</b>$help")
    }

    private fun contestCard(c: FactoryContestEntity): String = buildString {
        appendLine("🎉 <b>مسابقة / سحب: ${c.title}</b>")
        appendLine("━━━━━━━━━━━━━━━━")
        appendLine("🎁 الجائزة: <b>${c.prize}</b>")
        appendLine("🏆 عدد الفائزين: <b>${c.winnerCount}</b>")
        appendLine("👥 المشاركين الآن: <b>${c.participantIds().size}</b>")
        append("\nاضغط الزر بالأسفل للمشاركة!")
    }

    private fun contestKeyboard(c: FactoryContestEntity, isOwner: Boolean): List<List<InlineButton>> {
        val rows = mutableListOf(listOf(InlineButton("🎉 شارك في السحب", callbackData = "cnt:join:${c.id}")))
        if (isOwner && c.isActive) rows += listOf(InlineButton("🏆 اختيار الفائزين", callbackData = "cnt:draw:${c.id}"))
        return rows
    }
}
