package com.example.guardbot.factory.engines

import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryItemEntity
import com.example.guardbot.telegram.ApiResult
import com.example.guardbot.telegram.InlineButton
import org.json.JSONObject

/**
 * Engine 2: Feedback / Support Bot (FEEDBACK).
 * Forwards text & media from users directly to the bot owner with Reply / Ban / Unban inline buttons.
 */
class FeedbackEngine {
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
                    ctx.api.answerCallbackQuery(bot.token, cbId, "⚠️ اشترك في القناة أولاً", showAlert = true)
                    return
                }
                ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم التحقق!")
                ctx.editSmart(bot, chatId, messageId, msg.has("photo"), "✅ تم التحقق! أرسل رسالتك الآن ليصل إلى الإدارة.")
                return
            }
            if (!ctx.isOwner(bot, uid)) {
                ctx.api.answerCallbackQuery(bot.token, cbId, "⛔ خاص بصاحب البوت", showAlert = true)
                return
            }
            when {
                data.startsWith("fb:reply:") -> {
                    val target = data.removePrefix("fb:reply:").toLongOrNull() ?: return
                    ctx.pendingStates["${bot.botId}:$uid"] = "REPLY:$target"
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.api.sendMessage(bot.token, chatId, "✍️ أرسل الآن الرد (نص أو صورة أو ملف) للمستخدم <code>$target</code>:\n(أرسل /cancel للإلغاء)")
                }
                data.startsWith("fb:ban:") -> {
                    val target = data.removePrefix("fb:ban:").toLongOrNull() ?: return
                    ctx.repo.setSubscriberBlocked(bot.botId, target, true)
                    ctx.api.answerCallbackQuery(bot.token, cbId, "🚫 تم حظر المستخدم", showAlert = true)
                    ctx.repo.log(bot.botId, bot.firstName, "ACTION", "حظر المستخدم $target")
                }
                data.startsWith("fb:unban:") -> {
                    val target = data.removePrefix("fb:unban:").toLongOrNull() ?: return
                    ctx.repo.setSubscriberBlocked(bot.botId, target, false)
                    ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم فك الحظر", showAlert = true)
                }
                data == "fb:stats" -> {
                    val count = ctx.repo.countSubscribers(bot.botId)
                    ctx.api.answerCallbackQuery(bot.token, cbId, "إجمالي المراسلين: $count", showAlert = true)
                }
                data == "fb:bc" -> {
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
        val messageId = msg.optLong("message_id")
        val firstName = from.optString("first_name", "مستخدم")
        val username = from.optString("username", "")
        val text = (msg.optString("text").ifBlank { msg.optString("caption") }).trim()

        val (sub, _) = ctx.repo.recordSubscriber(bot.botId, uid, firstName, username)
        val pKey = "${bot.botId}:$uid"

        if (ctx.isOwner(bot, uid)) {
            if (text == "/cancel") {
                ctx.pendingStates.remove(pKey)
                ctx.api.sendMessage(bot.token, chatId, "✅ تم الإلغاء.")
                return
            }
            val pending = ctx.pendingStates[pKey]
            if (pending != null && pending.startsWith("REPLY:")) {
                val targetId = pending.removePrefix("REPLY:").toLongOrNull()
                ctx.pendingStates.remove(pKey)
                if (targetId != null) {
                    val res = ctx.api.copyMessage(bot.token, targetId, chatId, messageId)
                    if (res is ApiResult.Success) {
                        ctx.api.sendMessage(bot.token, chatId, "✅ تم إرسال ردك بنجاح إلى <code>$targetId</code>.")
                        ctx.repo.incrementBotActions(bot.botId)
                    } else {
                        ctx.api.sendMessage(bot.token, chatId, "⚠️ فشل الإرسال: ${(res as ApiResult.Error).message}")
                    }
                }
                return
            }
            if (pending == "BC" && text.isNotBlank()) {
                ctx.pendingStates.remove(pKey)
                val (sent, total) = ctx.broadcastToAll(bot, text)
                ctx.api.sendMessage(bot.token, chatId, "✅ تمت الإذاعة إلى <b>$sent</b> من <b>$total</b>.")
                return
            }
            if (text == "/start" || text == "احصائيات") {
                val count = ctx.repo.countSubscribers(bot.botId)
                ctx.sendPhotoOrText(
                    bot,
                    chatId,
                    "📩 <b>لوحة إدارة بوت التواصل — ${ctx.esc(bot.firstName)}</b>\n" +
                        "━━━━━━━━━━━━━━━━\n" +
                        "• عدد المستخدمين: <b>$count</b>\n" +
                        "• أي رسالة تصلك من الأعضاء ستظهر لك مع أزرار الرد والحظر مباشرة.",
                    listOf(listOf(InlineButton("📊 الإحصائيات", callbackData = "fb:stats"), InlineButton("📢 إذاعة", callbackData = "fb:bc")))
                )
                return
            }
            return
        }

        if (sub.isBlocked) {
            ctx.api.sendMessage(bot.token, chatId, "🚫 تم حظرك من مراسلة هذا البوت.")
            return
        }
        if (!ctx.checkForceSub(bot, uid)) {
            ctx.sendForceSubGate(bot, chatId, firstName)
            return
        }
        if (text == "/start") {
            ctx.sendPhotoOrText(
                bot,
                chatId,
                "📩 <b>${ctx.esc(bot.firstName)}</b>\n━━━━━━━━━━━━━━━━\n" +
                    ctx.formatWelcome(bot, uid, firstName, username) +
                    "\n\n✍️ أرسل رسالتك أو صورتك أو ملفك الآن وسأوصله للإدارة فوراً."
            )
            return
        }

        // Forward real message/media to owner
        val media = ctx.extractMedia(msg)
        val header = "📨 <b>رسالة جديدة من:</b> ${ctx.mention(uid, firstName)}\n" +
            "المعرف: ${if (username.isNotBlank()) "@$username" else "لا يوجد"} | ID: <code>$uid</code>\n" +
            "━━━━━━━━━━━━━━━━\n"
        val kb = listOf(
            listOf(InlineButton("↩️ رد مباشر", callbackData = "fb:reply:$uid")),
            listOf(
                InlineButton("🚫 حظر", callbackData = "fb:ban:$uid"),
                InlineButton("✅ فك الحظر", callbackData = "fb:unban:$uid")
            )
        )
        if (media != null) {
            ctx.api.sendMediaByFileId(bot.token, bot.ownerUserId, media.first, media.second, header + ctx.esc(text), kb)
        } else {
            ctx.api.sendMessage(bot.token, bot.ownerUserId, header + ctx.esc(text), keyboard = kb)
        }
        ctx.api.sendMessage(bot.token, chatId, "✅ تم استلام رسالتك وإرسالها للإدارة بنجاح.", replyToMessageId = messageId)
        ctx.repo.incrementBotActions(bot.botId)
        ctx.repo.log(bot.botId, bot.firstName, "ACTION", "رسالة دعم من $firstName ($uid)")
    }
}

/**
 * Engine 3: Menu & Buttons Builder Bot (MENU_BUILDER).
 * Owner creates URL or popup/info inline buttons and custom auto-replies from Telegram or the app.
 */
class MenuBuilderEngine {
    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        update.optJSONObject("callback_query")?.let { cb ->
            val cbId = cb.optString("id")
            val data = cb.optString("data")
            val uid = cb.optJSONObject("from")?.optLong("id") ?: return
            val msg = cb.optJSONObject("message") ?: return
            val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
            val messageId = msg.optLong("message_id")
            if (data == "fs:check") {
                ctx.invalidateForceSub(bot.botId, uid)
                if (!ctx.checkForceSub(bot, uid, true)) {
                    ctx.api.answerCallbackQuery(bot.token, cbId, "⚠️ اشترك في القناة أولاً", showAlert = true)
                    return
                }
                ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم التحقق!")
                sendMainMenu(bot, chatId, uid, cb.optJSONObject("from")?.optString("first_name", "عضو").orEmpty(), "", ctx)
                return
            }
            if (data.startsWith("mb:btn:")) {
                val id = data.removePrefix("mb:btn:").toLongOrNull() ?: return
                val item = ctx.repo.getItemById(id)
                if (item != null) {
                    ctx.repo.incrementItemCounter(id)
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(
                        bot,
                        chatId,
                        messageId,
                        msg.has("photo"),
                        "🔘 <b>${ctx.esc(item.title)}</b>\n━━━━━━━━━━━━━━━━\n${ctx.esc(item.body)}",
                        listOf(listOf(InlineButton("🔙 القائمة الرئيسية", callbackData = "mb:home")))
                    )
                } else {
                    ctx.api.answerCallbackQuery(bot.token, cbId, "الزر غير موجود", showAlert = true)
                }
                return
            }
            if (data == "mb:home") {
                ctx.api.answerCallbackQuery(bot.token, cbId)
                val rows = buildMenuKeyboard(bot, ctx)
                ctx.editSmart(bot, chatId, messageId, msg.has("photo"), "🔘 <b>${ctx.esc(bot.firstName)}</b>\nاختر من الأزرار بالأسفل:", rows)
                return
            }
            if (data == "mb:owner_help" && ctx.isOwner(bot, uid)) {
                ctx.api.answerCallbackQuery(bot.token, cbId)
                ctx.api.sendMessage(
                    bot.token,
                    chatId,
                    "⚙️ <b>إدارة أزرار البوت:</b>\n" +
                        "• إضافة زر رابط:\n<code>اضف زر الاسم | https://t.me/channel</code>\n" +
                        "• إضافة زر رسالة:\n<code>اضف زر الاسم | النص الذي سيظهر</code>\n" +
                        "• حذف زر:\n<code>حذف زر الاسم</code>\n" +
                        "• إضافة رد تلقائي:\n<code>اضف رد الكلمة => الرد</code>\n" +
                        "• إذاعة: <code>اذاعة النص</code>"
                )
            }
            return
        }

        val msg = update.optJSONObject("message") ?: return
        val chat = msg.optJSONObject("chat") ?: return
        if (chat.optString("type") != "private") return
        val from = msg.optJSONObject("from") ?: return
        val uid = from.optLong("id")
        val chatId = chat.optLong("id")
        val firstName = from.optString("first_name", "مستخدم")
        val username = from.optString("username", "")
        val text = msg.optString("text").trim()

        ctx.repo.recordSubscriber(bot.botId, uid, firstName, username)

        if (ctx.isOwner(bot, uid)) {
            when {
                text.startsWith("اضف زر ") && text.contains("|") -> {
                    val title = text.removePrefix("اضف زر ").substringBefore("|").trim()
                    val payload = text.substringAfter("|").trim()
                    if (title.isNotBlank() && payload.isNotBlank()) {
                        val isUrl = payload.startsWith("http://") || payload.startsWith("https://") || payload.startsWith("t.me/")
                        val url = if (payload.startsWith("t.me/")) "https://$payload" else payload
                        ctx.repo.addItem(
                            FactoryItemEntity(
                                botId = bot.botId,
                                kind = "BUTTON",
                                keyText = title,
                                title = title,
                                body = if (isUrl) "" else payload,
                                extra = if (isUrl) url else ""
                            )
                        )
                        ctx.api.sendMessage(bot.token, chatId, "✅ تم إضافة الزر <b>${ctx.esc(title)}</b> بنجاح!")
                        ctx.repo.incrementBotActions(bot.botId)
                        return
                    }
                }
                text.startsWith("حذف زر ") -> {
                    val title = text.removePrefix("حذف زر ").trim()
                    ctx.repo.deleteItemByKey(bot.botId, "BUTTON", title)
                    ctx.api.sendMessage(bot.token, chatId, "🗑 تم حذف الزر: <b>${ctx.esc(title)}</b>")
                    return
                }
                text.startsWith("اضف رد ") && text.contains("=>") -> {
                    val k = text.removePrefix("اضف رد ").substringBefore("=>").trim()
                    val v = text.substringAfter("=>").trim()
                    if (k.isNotBlank() && v.isNotBlank()) {
                        ctx.repo.addItem(FactoryItemEntity(botId = bot.botId, kind = "REPLY", keyText = k, body = v))
                        ctx.api.sendMessage(bot.token, chatId, "✅ تم إضافة رد: <b>${ctx.esc(k)}</b>")
                        return
                    }
                }
                text.startsWith("اذاعة ") -> {
                    val body = text.removePrefix("اذاعة ").trim()
                    val (sent, total) = ctx.broadcastToAll(bot, body)
                    ctx.api.sendMessage(bot.token, chatId, "✅ تمت الإذاعة إلى <b>$sent</b> من <b>$total</b>.")
                    return
                }
            }
        }

        if (!ctx.checkForceSub(bot, uid)) {
            ctx.sendForceSubGate(bot, chatId, firstName)
            return
        }
        if (text == "/start") {
            sendMainMenu(bot, chatId, uid, firstName, username, ctx)
            return
        }
        val reply = ctx.repo.findItemByKey(bot.botId, "REPLY", text)
        if (reply != null) {
            ctx.api.sendMessage(bot.token, chatId, ctx.esc(reply.body))
            ctx.repo.incrementItemCounter(reply.id)
        } else {
            sendMainMenu(bot, chatId, uid, firstName, username, ctx)
        }
    }

    private suspend fun sendMainMenu(
        bot: FactoryBotEntity,
        chatId: Long,
        userId: Long,
        firstName: String,
        username: String,
        ctx: ChildBotContext
    ) {
        val rows = buildMenuKeyboard(bot, ctx).toMutableList()
        if (ctx.isOwner(bot, userId)) {
            rows += listOf(InlineButton("⚙️ أوامر إدارة الأزرار", callbackData = "mb:owner_help"))
        }
        ctx.sendPhotoOrText(
            bot,
            chatId,
            "🔘 <b>${ctx.esc(bot.firstName)}</b>\n━━━━━━━━━━━━━━━━\n${ctx.formatWelcome(bot, userId, firstName, username)}",
            rows
        )
    }

    private suspend fun buildMenuKeyboard(bot: FactoryBotEntity, ctx: ChildBotContext): List<List<InlineButton>> {
        val items = ctx.repo.getItems(bot.botId, "BUTTON")
        if (items.isEmpty()) return emptyList()
        return items.chunked(2).map { row ->
            row.map { item ->
                if (item.extra.isNotBlank()) InlineButton(item.title, url = item.extra)
                else InlineButton(item.title, callbackData = "mb:btn:${item.id}")
            }
        }
    }
}

/**
 * Engine 4: Channel Manager & Auto-Signature Bot (CHANNEL_MANAGER).
 * Signs channel posts, deletes posts with banned words, approves join requests, and posts button cards.
 */
class ChannelManagerEngine {
    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        // 1. Real channel post moderation & auto-signature
        update.optJSONObject("channel_post")?.let { post ->
            val chatId = post.optJSONObject("chat")?.optLong("id") ?: return
            val messageId = post.optLong("message_id")
            val text = post.optString("text").ifBlank { post.optString("caption") }
            val banned = ctx.repo.getItems(bot.botId, "BANNED")
            if (text.isNotBlank() && banned.any { text.contains(it.keyText, ignoreCase = true) }) {
                ctx.api.deleteMessage(bot.token, chatId, messageId)
                ctx.repo.incrementBotActions(bot.botId)
                ctx.repo.log(bot.botId, bot.firstName, "ACTION", "حذف منشور يحتوي كلمة ممنوعة في قناة $chatId")
                return
            }
            if (bot.channelSignature.isNotBlank() && text.isNotBlank() && !text.contains(bot.channelSignature)) {
                val signed = "$text\n\n${bot.channelSignature}"
                if (post.has("text")) ctx.api.editMessageText(bot.token, chatId, messageId, ctx.esc(signed))
                else ctx.api.editMessageCaption(bot.token, chatId, messageId, ctx.esc(signed).take(1024))
                ctx.repo.incrementBotActions(bot.botId)
            }
            return
        }

        // 2. Real automatic chat_join_request approval
        update.optJSONObject("chat_join_request")?.let { req ->
            val chat = req.optJSONObject("chat") ?: return
            val user = req.optJSONObject("from") ?: return
            val chatId = chat.optLong("id")
            val userId = user.optLong("id")
            val res = ctx.api.approveChatJoinRequest(bot.token, chatId, userId)
            if (res is ApiResult.Success) {
                ctx.repo.recordSubscriber(bot.botId, userId, user.optString("first_name"), user.optString("username"))
                ctx.api.sendMessage(
                    bot.token,
                    userId,
                    "🎉 تم قبول طلب انضمامك تلقائياً إلى <b>${ctx.esc(chat.optString("title", "القناة"))}</b>!\nأهلاً بك معنا."
                )
                ctx.repo.incrementBotActions(bot.botId)
                ctx.repo.log(bot.botId, bot.firstName, "ACTION", "قبول طلب انضمام: ${user.optString("first_name")}")
            }
            return
        }

        // 3. Owner private commands
        val msg = update.optJSONObject("message") ?: return
        val chat = msg.optJSONObject("chat") ?: return
        if (chat.optString("type") != "private") return
        val from = msg.optJSONObject("from") ?: return
        val uid = from.optLong("id")
        val chatId = chat.optLong("id")
        val text = msg.optString("text").trim()

        if (!ctx.isOwner(bot, uid)) {
            ctx.sendPhotoOrText(bot, chatId, "📢 <b>${ctx.esc(bot.firstName)}</b>\nهذا البوت مخصص لإدارة القناة وتوقيع المنشورات وقبول طلبات الانضمام تلقائياً.")
            return
        }

        when {
            text == "/start" -> {
                ctx.sendPhotoOrText(
                    bot,
                    chatId,
                    buildString {
                        appendLine("📢 <b>لوحة إدارة القناة — ${ctx.esc(bot.firstName)}</b>")
                        appendLine("━━━━━━━━━━━━━━━━")
                        appendLine("التوقيع الحالي: ${if (bot.channelSignature.isNotBlank()) "<code>${ctx.esc(bot.channelSignature)}</code>" else "غير محدد"}")
                        appendLine("القناة المرتبطة: ${if (bot.forceSubChannel.isNotBlank()) "<code>${ctx.esc(bot.forceSubChannel)}</code>" else "غير محددة"}")
                        appendLine()
                        appendLine("• <code>تغيير التوقيع @Channel</code>")
                        appendLine("• <code>منع كلمة</code> — حذف أي منشور يحتويها")
                        append("• <code>نشر نص المنشور | اسم الزر => رابط</code>")
                    }
                )
            }
            text.startsWith("تغيير التوقيع ") -> {
                val sig = text.removePrefix("تغيير التوقيع ").trim()
                ctx.repo.saveBot(bot.copy(channelSignature = sig))
                ctx.api.sendMessage(bot.token, chatId, "✅ تم تحديث توقيع القناة إلى:\n<code>${ctx.esc(sig)}</code>")
            }
            text.startsWith("منع ") -> {
                val word = text.removePrefix("منع ").trim()
                if (word.isNotBlank()) {
                    ctx.repo.addItem(FactoryItemEntity(botId = bot.botId, kind = "BANNED", keyText = word))
                    ctx.api.sendMessage(bot.token, chatId, "🚫 تم منع الكلمة في منشورات القناة: <code>${ctx.esc(word)}</code>")
                }
            }
            text.startsWith("نشر ") -> {
                val raw = text.removePrefix("نشر ").trim()
                val channel = bot.forceSubChannel.trim()
                if (channel.isBlank()) {
                    ctx.api.sendMessage(bot.token, chatId, "⚠️ حدد معرف القناة أولاً من إعدادات البوت داخل التطبيق.")
                    return
                }
                val body = raw.substringBefore("|").trim()
                val btnPart = if (raw.contains("|") && raw.contains("=>")) raw.substringAfter("|").trim() else ""
                val kb = if (btnPart.isNotBlank()) {
                    val bt = btnPart.substringBefore("=>").trim()
                    val url = btnPart.substringAfter("=>").trim()
                    listOf(listOf(InlineButton(bt, url = if (url.startsWith("http")) url else "https://$url")))
                } else null
                val chatRes = ctx.api.getChat(bot.token, channel)
                if (chatRes is ApiResult.Success) {
                    val targetId = chatRes.data.optLong("id")
                    val postText = if (bot.channelSignature.isNotBlank()) "$body\n\n${bot.channelSignature}" else body
                    val sr = ctx.api.sendMessage(bot.token, targetId, ctx.esc(postText), keyboard = kb)
                    if (sr is ApiResult.Success) ctx.api.sendMessage(bot.token, chatId, "✅ تم نشر المنشور في القناة بنجاح!")
                    else ctx.api.sendMessage(bot.token, chatId, "⚠️ تعذر النشر: ${(sr as ApiResult.Error).message}")
                } else {
                    ctx.api.sendMessage(bot.token, chatId, "⚠️ تعذر الوصول للقناة، تأكد أن البوت مشرف بها.")
                }
            }
        }
    }
}
