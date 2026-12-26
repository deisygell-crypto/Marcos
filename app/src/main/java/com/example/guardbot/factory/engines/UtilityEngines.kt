package com.example.guardbot.factory.engines

import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryItemEntity
import com.example.guardbot.telegram.InlineButton
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Engine 8: Digital Store & Order Routing Bot (STORE).
 */
class StoreEngine {
    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        update.optJSONObject("callback_query")?.let { cb ->
            val cbId = cb.optString("id")
            val data = cb.optString("data")
            val from = cb.optJSONObject("from") ?: return
            val uid = from.optLong("id")
            val firstName = from.optString("first_name", "عميل")
            val username = from.optString("username", "")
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
                sendCatalog(bot, chatId, uid, ctx)
                return
            }

            when {
                data == "st:list" -> {
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    val products = ctx.repo.getItems(bot.botId, "PRODUCT")
                    val kb = products.map { p -> listOf(InlineButton("🛍 ${p.title} — ${p.price}", callbackData = "st:view:${p.id}")) }
                    ctx.editSmart(bot, chatId, messageId, msg.has("photo"), "🛍 <b>منتجات ${ctx.esc(bot.firstName)} (${products.size}):</b>", kb)
                }
                data.startsWith("st:view:") -> {
                    val id = data.removePrefix("st:view:").toLongOrNull() ?: return
                    val p = ctx.repo.getItemById(id) ?: return
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    val card = "🛍 <b>${ctx.esc(p.title)}</b>\n💰 السعر: <b>${ctx.esc(p.price)}</b>\n━━━━━━━━━━━━━━━━\n${ctx.esc(p.body)}"
                    val kb = listOf(
                        listOf(InlineButton("🛒 اطلب الآن", callbackData = "st:order:${p.id}")),
                        listOf(InlineButton("🔙 العودة للمنتجات", callbackData = "st:list"))
                    )
                    ctx.editSmart(bot, chatId, messageId, msg.has("photo"), card, kb)
                }
                data.startsWith("st:order:") -> {
                    val id = data.removePrefix("st:order:").toLongOrNull() ?: return
                    val p = ctx.repo.getItemById(id) ?: return
                    ctx.repo.incrementItemCounter(id)
                    ctx.repo.incrementBotActions(bot.botId)
                    ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم إرسال طلبك لصاحب المتجر!", showAlert = true)
                    val orderMsg = buildString {
                        appendLine("🛒 <b>طلب جديد في ${ctx.esc(bot.firstName)}</b>")
                        appendLine("━━━━━━━━━━━━━━━━")
                        appendLine("المنتج: <b>${ctx.esc(p.title)}</b> (${ctx.esc(p.price)})")
                        appendLine("العميل: ${ctx.mention(uid, firstName)}")
                        append("المعرف: ${if (username.isNotBlank()) "@$username" else "بدون معرف"} | ID: <code>$uid</code>")
                    }
                    val ownerKb = listOf(
                        listOf(
                            InlineButton("✅ قبول الطلب", callbackData = "st:acc:$uid:$id"),
                            InlineButton("❌ رفض الطلب", callbackData = "st:rej:$uid:$id")
                        )
                    )
                    ctx.api.sendMessage(bot.token, bot.ownerUserId, orderMsg, keyboard = ownerKb)
                    ctx.repo.log(bot.botId, bot.firstName, "ACTION", "طلب منتج ${p.title} من $firstName")
                }
                data.startsWith("st:acc:") || data.startsWith("st:rej:") -> {
                    if (!ctx.isOwner(bot, uid)) return
                    val parts = data.split(":")
                    val target = parts.getOrNull(2)?.toLongOrNull() ?: return
                    val accepted = data.startsWith("st:acc:")
                    val reply = if (accepted) "✅ تم قبول طلبك من إدارة <b>${ctx.esc(bot.firstName)}</b>! سيتم التواصل معك لإتمام التسليم."
                    else "❌ نعتذر، تم رفض طلبك من إدارة <b>${ctx.esc(bot.firstName)}</b>."
                    ctx.api.sendMessage(bot.token, target, reply)
                    ctx.api.answerCallbackQuery(bot.token, cbId, if (accepted) "تم إشعار العميل بالقبول" else "تم إشعار العميل بالرفض")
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
        val text = msg.optString("text").trim()

        ctx.repo.recordSubscriber(bot.botId, uid, from.optString("first_name", "عميل"), from.optString("username"))

        if (ctx.isOwner(bot, uid)) {
            if (text.startsWith("اضف منتج ") && text.contains("|")) {
                val parts = text.removePrefix("اضف منتج ").split("|").map { it.trim() }
                val title = parts.getOrNull(0).orEmpty()
                val price = parts.getOrNull(1).orEmpty().ifBlank { "مجاني" }
                val desc = parts.getOrNull(2).orEmpty().ifBlank { "لا يوجد وصف إضافي." }
                if (title.isNotBlank()) {
                    ctx.repo.addItem(FactoryItemEntity(botId = bot.botId, kind = "PRODUCT", keyText = title, title = title, price = price, body = desc))
                    ctx.api.sendMessage(bot.token, chatId, "✅ تمت إضافة المنتج <b>${ctx.esc(title)}</b> بسعر <b>${ctx.esc(price)}</b>.")
                    return
                }
            }
            if (text.startsWith("حذف منتج ")) {
                val title = text.removePrefix("حذف منتج ").trim()
                ctx.repo.deleteItemByKey(bot.botId, "PRODUCT", title)
                ctx.api.sendMessage(bot.token, chatId, "🗑 تم حذف المنتج: <b>${ctx.esc(title)}</b>")
                return
            }
        }

        if (!ctx.checkForceSub(bot, uid)) {
            ctx.sendForceSubGate(bot, chatId, from.optString("first_name", "عميل"))
            return
        }
        sendCatalog(bot, chatId, uid, ctx)
    }

    private suspend fun sendCatalog(bot: FactoryBotEntity, chatId: Long, uid: Long, ctx: ChildBotContext) {
        val products = ctx.repo.getItems(bot.botId, "PRODUCT")
        val kb = products.map { p -> listOf(InlineButton("🛍 ${p.title} — ${p.price}", callbackData = "st:view:${p.id}")) }
        val text = buildString {
            appendLine("🛍 <b>متجر ${ctx.esc(bot.firstName)}</b>")
            appendLine("━━━━━━━━━━━━━━━━")
            if (products.isEmpty()) appendLine("لا توجد منتجات مضافة حالياً.")
            else appendLine("تصفح المنتجات واضغط على أي منتج للطلب:")
            if (ctx.isOwner(bot, uid)) {
                append("\n⚙️ لإضافة منتج:\n<code>اضف منتج الاسم | السعر | الوصف</code>\n<code>حذف منتج الاسم</code>")
            }
        }
        ctx.sendPhotoOrText(bot, chatId, text, kb.ifEmpty { null })
    }
}

/**
 * Engine 9: Interactive Games & Quiz Bot (GAMES).
 * Real Tic-Tac-Toe (X-O), Rock-Paper-Scissors, and Arabic Trivia awarding points.
 */
class GamesEngine {
    private val tttGames = ConcurrentHashMap<String, CharArray>()
    private val triviaBank = listOf(
        Triple("ما هي عاصمة المملكة العربية السعودية؟", listOf("الرياض", "جدة", "الدمام"), 0),
        Triple("كم عدد أيام السنة الكبيسة؟", listOf("365", "366", "364"), 1),
        Triple("ما هو أكبر كوكب في المجموعة الشمسية؟", listOf("المريخ", "زحل", "المشتري"), 2),
        Triple("من هو مخترع المصباح الكهربائي؟", listOf("توماس إديسون", "نيوتن", "أينشتاين"), 0),
        Triple("ما هي أكبر قارة في العالم من حيث المساحة؟", listOf("أفريقيا", "آسيا", "أوروبا"), 1),
        Triple("كم عدد ألوان قوس قزح؟", listOf("5", "7", "9"), 1),
        Triple("ما هو أسرع حيوان بري؟", listOf("الفهد", "الأسد", "الغزال"), 0),
        Triple("في أي دولة تقع الأهرامات؟", listOf("العراق", "مصر", "المغرب"), 1)
    )

    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        update.optJSONObject("callback_query")?.let { cb ->
            val cbId = cb.optString("id")
            val data = cb.optString("data")
            val from = cb.optJSONObject("from") ?: return
            val uid = from.optLong("id")
            val msg = cb.optJSONObject("message") ?: return
            val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
            val messageId = msg.optLong("message_id")
            val isPhoto = msg.has("photo")
            ctx.repo.recordSubscriber(bot.botId, uid, from.optString("first_name", "لاعب"), from.optString("username"))

            when {
                data == "gm:home" -> {
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(bot, chatId, messageId, isPhoto, "🎮 <b>ألعاب ${ctx.esc(bot.firstName)}</b>\nاختر لعبتك المفضلة:", menuKeyboard())
                }
                data == "gm:ttt:new" -> {
                    val board = CharArray(9) { ' ' }
                    tttGames["${bot.botId}:$chatId:$uid"] = board
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(bot, chatId, messageId, isPhoto, "⭕ <b>لعبة إكس أو (X-O)</b>\nدورك (❌):", tttKeyboard(board))
                }
                data.startsWith("gm:ttt:") -> {
                    val idx = data.removePrefix("gm:ttt:").toIntOrNull() ?: return
                    val gk = "${bot.botId}:$chatId:$uid"
                    val board = tttGames[gk] ?: CharArray(9) { ' ' }.also { tttGames[gk] = it }
                    if (board[idx] != ' ') {
                        ctx.api.answerCallbackQuery(bot.token, cbId, "الخانة مشغولة!")
                        return
                    }
                    board[idx] = 'X'
                    var winner = checkWinner(board)
                    if (winner == null && board.any { it == ' ' }) {
                        val empty = board.indices.filter { board[it] == ' ' }
                        val botMove = empty.random()
                        board[botMove] = 'O'
                        winner = checkWinner(board)
                    }
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    val status = when {
                        winner == 'X' -> {
                            ctx.repo.addSubscriberPoints(bot.botId, uid, 3)
                            tttGames.remove(gk)
                            "🏆 مبروك! فزت على البوت (+3 نقاط)"
                        }
                        winner == 'O' -> {
                            tttGames.remove(gk)
                            "🤖 فاز البوت هذه المرة! جرّب مجدداً."
                        }
                        board.none { it == ' ' } -> {
                            tttGames.remove(gk)
                            "🤝 تعادل! لعبة رائعة."
                        }
                        else -> "⭕ <b>لعبة إكس أو (X-O)</b>\nدورك (❌):"
                    }
                    val kb = if (tttGames.containsKey(gk)) tttKeyboard(board)
                    else listOf(listOf(InlineButton("🔁 العب مجدداً", callbackData = "gm:ttt:new"), InlineButton("🔙 القائمة", callbackData = "gm:home")))
                    ctx.editSmart(bot, chatId, messageId, isPhoto, status, kb)
                }
                data == "gm:rps" -> {
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(
                        bot,
                        chatId,
                        messageId,
                        isPhoto,
                        "✊✋✌️ <b>حجرة ورقة مقص</b>\nاختر حركتك:",
                        listOf(
                            listOf(
                                InlineButton("✊ حجرة", callbackData = "gm:rps:0"),
                                InlineButton("✋ ورقة", callbackData = "gm:rps:1"),
                                InlineButton("✌️ مقص", callbackData = "gm:rps:2")
                            ),
                            listOf(InlineButton("🔙 القائمة", callbackData = "gm:home"))
                        )
                    )
                }
                data.startsWith("gm:rps:") -> {
                    val userPick = data.removePrefix("gm:rps:").toIntOrNull() ?: return
                    val botPick = (0..2).random()
                    val names = listOf("✊ حجرة", "✋ ورقة", "✌️ مقص")
                    val outcome = when {
                        userPick == botPick -> "🤝 تعادل!"
                        (userPick == 0 && botPick == 2) || (userPick == 1 && botPick == 0) || (userPick == 2 && botPick == 1) -> {
                            ctx.repo.addSubscriberPoints(bot.botId, uid, 1)
                            "🏆 فزت! (+1 نقطة)"
                        }
                        else -> "🤖 فاز البوت!"
                    }
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(
                        bot,
                        chatId,
                        messageId,
                        isPhoto,
                        "أنت: <b>${names[userPick]}</b>\nالبوت: <b>${names[botPick]}</b>\n\n$outcome",
                        listOf(listOf(InlineButton("🔁 مرة أخرى", callbackData = "gm:rps"), InlineButton("🔙 القائمة", callbackData = "gm:home")))
                    )
                }
                data == "gm:quiz" -> {
                    val qIdx = triviaBank.indices.random()
                    val q = triviaBank[qIdx]
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    val kb = q.second.mapIndexed { optIdx, opt -> listOf(InlineButton(opt, callbackData = "gm:qa:$qIdx:$optIdx")) } +
                        listOf(listOf(InlineButton("🔙 القائمة", callbackData = "gm:home")))
                    ctx.editSmart(bot, chatId, messageId, isPhoto, "🧠 <b>سؤال ثقافي:</b>\n${q.first}", kb)
                }
                data.startsWith("gm:qa:") -> {
                    val parts = data.split(":")
                    val qIdx = parts.getOrNull(2)?.toIntOrNull() ?: return
                    val optIdx = parts.getOrNull(3)?.toIntOrNull() ?: return
                    val q = triviaBank.getOrNull(qIdx) ?: return
                    val ok = optIdx == q.third
                    if (ok) ctx.repo.addSubscriberPoints(bot.botId, uid, 2)
                    ctx.api.answerCallbackQuery(bot.token, cbId, if (ok) "✅ إجابة صحيحة +2 نقطة!" else "❌ خطأ!", showAlert = true)
                    ctx.editSmart(
                        bot,
                        chatId,
                        messageId,
                        isPhoto,
                        if (ok) "✅ <b>أحسنت! إجابة صحيحة (+2 نقطة)</b>\nالإجابة: ${q.second[q.third]}"
                        else "❌ <b>إجابة خاطئة!</b>\nالإجابة الصحيحة هي: <b>${q.second[q.third]}</b>",
                        listOf(listOf(InlineButton("🧠 سؤال جديد", callbackData = "gm:quiz"), InlineButton("🔙 القائمة", callbackData = "gm:home")))
                    )
                }
                data == "gm:top" -> {
                    val top = ctx.repo.getTopSubscribers(bot.botId)
                    val body = buildString {
                        appendLine("🏆 <b>متصدري الألعاب:</b>")
                        appendLine("━━━━━━━━━━━━━━━━")
                        if (top.isEmpty()) append("لا يوجد لاعبون بعد.")
                        top.forEachIndexed { idx, s -> appendLine("${idx + 1}. ${ctx.esc(s.firstName)} — <b>${s.points}</b> نقطة") }
                    }
                    ctx.api.answerCallbackQuery(bot.token, cbId)
                    ctx.editSmart(bot, chatId, messageId, isPhoto, body, listOf(listOf(InlineButton("🔙 القائمة", callbackData = "gm:home"))))
                }
            }
            return
        }

        val msg = update.optJSONObject("message") ?: return
        val from = msg.optJSONObject("from") ?: return
        val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
        val uid = from.optLong("id")
        ctx.repo.recordSubscriber(bot.botId, uid, from.optString("first_name", "لاعب"), from.optString("username"))
        val text = msg.optString("text").trim()
        if (text == "/start" || text == "العاب" || text == "ألعاب" || msg.optJSONObject("chat")?.optString("type") == "private") {
            ctx.sendPhotoOrText(
                bot,
                chatId,
                "🎭 <b>أهلاً بك في ألعاب ${ctx.esc(bot.firstName)}!</b>\nالعب واربح نقاط حقيقية وتصدر القائمة:",
                menuKeyboard()
            )
        }
    }

    private fun menuKeyboard(): List<List<InlineButton>> = listOf(
        listOf(InlineButton("⭕ لعبة X-O", callbackData = "gm:ttt:new"), InlineButton("✊ حجرة ورقة مقص", callbackData = "gm:rps")),
        listOf(InlineButton("🧠 سؤال ثقافي", callbackData = "gm:quiz"), InlineButton("🏆 المتصدرين", callbackData = "gm:top"))
    )

    private fun tttKeyboard(board: CharArray): List<List<InlineButton>> =
        (0..2).map { r ->
            (0..2).map { c ->
                val i = r * 3 + c
                val lbl = when (board[i]) { 'X' -> "❌"; 'O' -> "⭕"; else -> "⬜" }
                InlineButton(lbl, callbackData = "gm:ttt:$i")
            }
        }

    private fun checkWinner(b: CharArray): Char? {
        val lines = arrayOf(
            intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
            intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
            intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
        )
        for (l in lines) {
            if (b[l[0]] != ' ' && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]]
        }
        return null
    }
}

/**
 * Engine 10: Notes & File Saver with Shareable Deep Links (SAVER).
 */
class SaverEngine {
    suspend fun handleUpdate(update: JSONObject, bot: FactoryBotEntity, ctx: ChildBotContext) {
        update.optJSONObject("callback_query")?.let { cb ->
            val cbId = cb.optString("id")
            val data = cb.optString("data")
            val uid = cb.optJSONObject("from")?.optLong("id") ?: return
            val msg = cb.optJSONObject("message") ?: return
            val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
            if (data == "fs:check") {
                ctx.invalidateForceSub(bot.botId, uid)
                if (!ctx.checkForceSub(bot, uid, true)) {
                    ctx.api.answerCallbackQuery(bot.token, cbId, "⚠️ اشترك في القناة أولاً!", showAlert = true)
                    return
                }
                ctx.api.answerCallbackQuery(bot.token, cbId, "✅ تم التحقق!")
                return
            }
            if (data.startsWith("sv:del:") && ctx.isOwner(bot, uid)) {
                val id = data.removePrefix("sv:del:").toLongOrNull() ?: return
                ctx.repo.deleteItemById(id)
                ctx.api.answerCallbackQuery(bot.token, cbId, "🗑 تم حذف الملف/الملاحظة", showAlert = true)
                return
            }
            if (data == "sv:list" && ctx.isOwner(bot, uid)) {
                ctx.api.answerCallbackQuery(bot.token, cbId)
                val items = ctx.repo.getItems(bot.botId, "NOTE").take(15)
                if (items.isEmpty()) {
                    ctx.api.sendMessage(bot.token, chatId, "📭 لا توجد ملفات أو ملاحظات محفوظة بعد.")
                    return
                }
                val body = buildString {
                    appendLine("🗂 <b>المحفوظات (${items.size}):</b>")
                    items.forEach { n ->
                        appendLine("• <code>${n.keyText}</code> — ${n.counter} مشاهدة\n  https://t.me/${bot.username}?start=note_${n.keyText}")
                    }
                }
                ctx.api.sendMessage(bot.token, chatId, body)
            }
            return
        }

        val msg = update.optJSONObject("message") ?: return
        val chat = msg.optJSONObject("chat") ?: return
        if (chat.optString("type") != "private") return
        val from = msg.optJSONObject("from") ?: return
        val uid = from.optLong("id")
        val chatId = chat.optLong("id")
        val text = (msg.optString("text").ifBlank { msg.optString("caption") }).trim()

        ctx.repo.recordSubscriber(bot.botId, uid, from.optString("first_name", "عضو"), from.optString("username"))

        if (!ctx.checkForceSub(bot, uid)) {
            ctx.sendForceSubGate(bot, chatId, from.optString("first_name", "عضو"))
            return
        }

        // Deep link retrieval: `/start note_<code>`
        if (text.startsWith("/start note_")) {
            val code = text.removePrefix("/start note_").trim()
            val item = ctx.repo.findItemByKey(bot.botId, "NOTE", code)
            if (item == null) {
                ctx.api.sendMessage(bot.token, chatId, "⚠️ لم يتم العثور على هذا الملف أو الملاحظة.")
                return
            }
            ctx.repo.incrementItemCounter(item.id)
            if (item.fileId.isNotBlank()) {
                ctx.api.sendMediaByFileId(bot.token, chatId, item.fileType, item.fileId, ctx.esc(item.body))
            } else {
                ctx.api.sendMessage(bot.token, chatId, "📝 <b>ملاحظة محفوظة:</b>\n━━━━━━━━━━━━━━━━\n${ctx.esc(item.body)}")
            }
            ctx.repo.incrementBotActions(bot.botId)
            return
        }

        if (text == "/start") {
            val kb = if (ctx.isOwner(bot, uid)) listOf(listOf(InlineButton("🗂 عرض محفوظاتي", callbackData = "sv:list"))) else null
            ctx.sendPhotoOrText(
                bot,
                chatId,
                "📝 <b>${ctx.esc(bot.firstName)} — خزنة الملفات والملاحظات</b>\n━━━━━━━━━━━━━━━━\n" +
                    if (ctx.isOwner(bot, uid)) "أرسل لي أي نص أو صورة أو فيديو أو ملف الآن وسأحفظه لك وأعطيك <b>رابط مشاركة خاص</b> فوراً!"
                    else "استخدم الروابط الخاصة للوصول إلى الملفات والملاحظات المشاركة معك.",
                kb
            )
            return
        }

        if (!ctx.isOwner(bot, uid)) {
            ctx.api.sendMessage(bot.token, chatId, "ℹ️ الحفظ متاح لمالك البوت فقط. افتح رابط مشاركة صالح لعرض المحتوى.")
            return
        }

        // Save note or media file_id
        val media = ctx.extractMedia(msg)
        val code = UUID.randomUUID().toString().replace("-", "").take(6)
        val id = ctx.repo.addItem(
            FactoryItemEntity(
                botId = bot.botId,
                kind = "NOTE",
                keyText = code,
                title = media?.first ?: "نص",
                body = text,
                fileId = media?.second.orEmpty(),
                fileType = media?.first.orEmpty()
            )
        )
        val shareUrl = "https://t.me/${bot.username}?start=note_$code"
        ctx.api.sendMessage(
            bot.token,
            chatId,
            "✅ <b>تم الحفظ بنجاح!</b>\nالكود: <code>$code</code>\n🔗 رابط المشاركة:\n<code>$shareUrl</code>",
            keyboard = listOf(listOf(InlineButton("🗑 حذف", callbackData = "sv:del:$id")))
        )
        ctx.repo.incrementBotActions(bot.botId)
        ctx.repo.log(bot.botId, bot.firstName, "ACTION", "حفظ ${media?.first ?: "ملاحظة"} بالكود $code")
    }
}
