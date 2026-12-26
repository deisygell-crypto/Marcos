package com.example.guardbot.telegram

import com.example.guardbot.data.BotPrefsStore
import com.example.guardbot.data.BotRole
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.data.GuardRepository
import org.json.JSONObject

class BotCommandHandler(
    private val engine: ProtectionEngine,
    private val api: TelegramApiClient,
    private val repository: GuardRepository,
    private val prefsStore: BotPrefsStore
) {
    suspend fun tryHandleCommand(
        msg: JSONObject,
        group: GroupConfigEntity,
        userId: Long,
        userName: String,
        username: String,
        role: BotRole,
        ownerId: Long,
        token: String,
        botUsername: String
    ): Boolean {
        val raw = msg.optString("text", "").trim()
        val text = raw.substringBefore("@$botUsername").trim()
        val chatId = group.chatId
        val msgId = msg.optLong("message_id")
        val replyMsg = msg.optJSONObject("reply_to_message")
        val replyUser = replyMsg?.optJSONObject("from")

        // STRICT ADMIN-ONLY MODE: Regular members cannot trigger commands or menus when enabled
        if (group.adminOnlyCommands && role.level < BotRole.ADMIN.level) {
            return false
        }

        // --- Public / Member Info Commands (only reached if adminOnlyCommands is disabled OR caller is Admin/Owner) ---
        when (text) {
            "ايدي", "/id", "آيدي", "id" -> {
                val target = replyUser ?: msg.optJSONObject("from")
                val tid = target?.optLong("id") ?: userId
                val tname = target?.optString("first_name", userName) ?: userName
                val tuser = target?.optString("username", "") ?: ""
                val trole = engine.resolveEffectiveRole(token, chatId, tid, ownerId)
                val info = buildString {
                    appendLine("<b>بطاقة العضو</b>")
                    appendLine("━━━━━━━━━━━━━━━━")
                    appendLine("الاسم: ${engine.userMention(tid, tname)}")
                    appendLine("الآيدي: <code>$tid</code>")
                    appendLine("المعرف: ${if (tuser.isNotBlank()) "@$tuser" else "لا يوجد"}")
                    appendLine("الرتبة في المجموعة: <b>${trole.labelAr}</b>")
                    append("معرف المجموعة: <code>$chatId</code>")
                }
                api.sendMessage(token, chatId, info, replyToMessageId = msgId)
                return true
            }
            "كشف" -> {
                if (replyUser != null) {
                    val tid = replyUser.optLong("id")
                    val tname = replyUser.optString("first_name", "عضو")
                    val tuser = replyUser.optString("username", "")
                    val trole = engine.resolveEffectiveRole(token, chatId, tid, ownerId)
                    api.sendMessage(
                        token, chatId,
                        "الاسم: ${engine.userMention(tid, tname)}\nالآيدي: <code>$tid</code>\nالمعرف: ${if (tuser.isNotBlank()) "@$tuser" else "لا يوجد"}\nالرتبة: <b>${trole.labelAr}</b>",
                        replyToMessageId = msgId
                    )
                    return true
                }
            }
            "القوانين", "/rules", "قوانين" -> {
                api.sendMessage(
                    token, chatId,
                    "<b>قوانين ${TelegramKeyboardBuilder.escapeHtml(group.title)}</b>\n━━━━━━━━━━━━━━━━\n${TelegramKeyboardBuilder.escapeHtml(group.rulesText)}",
                    replyToMessageId = msgId
                )
                return true
            }
            "رتبتي", "الرتبة" -> {
                api.sendMessage(token, chatId, "رتبتك في هذه المجموعة: <b>${role.labelAr}</b>", replyToMessageId = msgId)
                return true
            }
            "الاحصائيات", "الإحصائيات" -> {
                api.sendMessage(
                    token, chatId,
                    "<b>إحصائيات ${TelegramKeyboardBuilder.escapeHtml(group.title)}</b>\n━━━━━━━━━━━━━━━━\nالأعضاء: <b>${group.memberCount}</b>\nالرسائل المفحوصة: <b>${group.totalMessagesProcessed}</b>\nالمخالفات الممنوعة: <b>${group.totalBlockedActions}</b>\nالمنضمون الجدد: <b>${group.totalJoinsHandled}</b>",
                    replyToMessageId = msgId
                )
                return true
            }
            "الأوامر", "الاوامر", "/help" -> {
                engine.sendBotPhotoMessage(
                    token = token,
                    chatId = chatId,
                    caption = TelegramKeyboardBuilder.helpSectionText("main"),
                    replyToMessageId = msgId,
                    keyboard = TelegramKeyboardBuilder.helpMenuKeyboard(if (role.level >= BotRole.ADMIN.level) chatId else null)
                )
                return true
            }
            "المشرفين" -> {
                val ids = engine.getAdminIdsCached(token, chatId, forceRefresh = true)
                api.sendMessage(token, chatId, "عدد المشرفين في هذه المجموعة: <b>${ids.size}</b>", replyToMessageId = msgId)
                return true
            }
        }

        // --- Admin & Manager Commands ONLY ---
        if (role.level < BotRole.ADMIN.level) return false

        // Global Bot Force-Sub Gate: Group Manager/Admin must subscribe to bot's official channel to activate/control
        val isControlCommand = text == "تفعيل" || text == "لوحة" || text == "لوحه" ||
            text == "اعدادات" || text == "الإعدادات" || text == "الاعدادات" ||
            text == "/panel" || text == "/settings" ||
            text.startsWith("قفل ") || text.startsWith("فتح ") ||
            text.startsWith("منع ") || text.startsWith("اضف رد ") ||
            text.startsWith("أضف رد ") || text.startsWith("تغيير ")
        if (isControlCommand && !engine.checkGlobalForceSub(token, userId, ownerId)) {
            engine.sendGroupForceSubGate(token, chatId, group.title, userId, userName)
            return true
        }

        when (text) {
            "لوحة", "لوحه", "اعدادات", "الإعدادات", "الاعدادات", "/panel", "/settings" -> {
                engine.sendBotPhotoMessage(
                    token = token,
                    chatId = chatId,
                    caption = TelegramKeyboardBuilder.mainPanelText(group),
                    replyToMessageId = msgId,
                    keyboard = TelegramKeyboardBuilder.mainPanelKeyboard(group)
                )
                return true
            }
            "تفعيل" -> {
                val updated = group.copy(isActivated = true, activatedByUserId = userId)
                repository.saveGroup(updated)
                repository.log(chatId, group.title, "SYSTEM", "تفعيل الحماية بواسطة $userName", userId, userName)
                engine.sendBotPhotoMessage(
                    token = token,
                    chatId = chatId,
                    caption = "🛡 تم <b>تفعيل</b> الحماية في <b>${TelegramKeyboardBuilder.escapeHtml(group.title)}</b> بنجاح.\nالنظام معزول تماماً لهذه المجموعة ويعمل لمدير الجروب والمشرفين فقط.",
                    replyToMessageId = msgId,
                    keyboard = TelegramKeyboardBuilder.mainPanelKeyboard(updated)
                )
                return true
            }
            "تعطيل" -> {
                val updated = group.copy(isActivated = false)
                repository.saveGroup(updated)
                repository.log(chatId, group.title, "SYSTEM", "تعطيل الحماية بواسطة $userName", userId, userName)
                api.sendMessage(token, chatId, "تم <b>تعطيل</b> الحماية مؤقتاً في هذه المجموعة فقط.", replyToMessageId = msgId)
                return true
            }
            "تحديث" -> {
                engine.invalidateAdminCache(chatId)
                val admins = engine.getAdminIdsCached(token, chatId, true)
                val countRes = api.getChatMemberCount(token, chatId)
                val count = if (countRes is ApiResult.Success) countRes.data else group.memberCount
                repository.saveGroup(group.copy(memberCount = count))
                api.sendMessage(token, chatId, "تم التحديث بنجاح.\nالأعضاء: <b>$count</b> | المشرفون: <b>${admins.size}</b>", replyToMessageId = msgId)
                return true
            }
            "قفل الكل" -> {
                repository.saveGroup(group.copy(lockAllChat = true))
                api.setChatAllPermissions(token, chatId, canSend = false)
                repository.log(chatId, group.title, "LOCK", "قفل الدردشة بالكامل", userId, userName)
                api.sendMessage(token, chatId, "تم <b>قفل الدردشة</b> بالكامل للأعضاء.", replyToMessageId = msgId)
                return true
            }
            "فتح الكل" -> {
                repository.saveGroup(group.copy(lockAllChat = false))
                api.setChatAllPermissions(token, chatId, canSend = true)
                repository.log(chatId, group.title, "LOCK", "فتح الدردشة بالكامل", userId, userName)
                api.sendMessage(token, chatId, "تم <b>فتح الدردشة</b> للجميع.", replyToMessageId = msgId)
                return true
            }
            "حذف" -> {
                if (replyMsg != null) {
                    api.deleteMessage(token, chatId, replyMsg.optLong("message_id"))
                    api.deleteMessage(token, chatId, msgId)
                    repository.log(chatId, group.title, "DELETE", "حذف رسالة بالرد بواسطة $userName", userId, userName)
                    return true
                }
            }
            "تثبيت" -> {
                if (replyMsg != null) {
                    api.pinChatMessage(token, chatId, replyMsg.optLong("message_id"))
                    api.sendMessage(token, chatId, "تم تثبيت الرسالة بنجاح.", replyToMessageId = msgId)
                    return true
                }
            }
            "الغاء تثبيت", "إلغاء تثبيت" -> {
                api.unpinChatMessage(token, chatId, replyMsg?.optLong("message_id"))
                api.sendMessage(token, chatId, "تم إلغاء التثبيت.", replyToMessageId = msgId)
                return true
            }
            "الكلمات الممنوعة" -> {
                val words = repository.getBannedWords(chatId)
                val body = if (words.isEmpty()) "لا توجد كلمات ممنوعة في هذه المجموعة."
                else words.joinToString(" • ") { "<code>${TelegramKeyboardBuilder.escapeHtml(it.word)}</code>" }
                api.sendMessage(token, chatId, "<b>الكلمات الممنوعة (${words.size}):</b>\n$body", replyToMessageId = msgId)
                return true
            }
            "الردود" -> {
                val replies = repository.getCustomReplies(chatId)
                val body = if (replies.isEmpty()) "لا توجد ردود مخصصة في هذه المجموعة."
                else replies.joinToString("\n") { "• <code>${TelegramKeyboardBuilder.escapeHtml(it.trigger)}</code>" }
                api.sendMessage(token, chatId, "<b>الردود المخصصة (${replies.size}):</b>\n$body", replyToMessageId = msgId)
                return true
            }
        }

        // Targeted moderation commands (reply or user ID)
        val target = resolveTarget(replyUser, text)
        if (text.startsWith("حظر")) {
            target?.let { (tid, tname, _) ->
                engine.applyPunishment(token, group, tid, tname, "ban", 0, "بأمر المشرف $userName")
                return true
            }
        }
        if (text.startsWith("الغاء حظر") || text.startsWith("إلغاء حظر") || text.startsWith("فك حظر")) {
            target?.let { (tid, tname, _) ->
                api.unbanChatMember(token, chatId, tid)
                repository.setRole(chatId, tid, tname, "", BotRole.MEMBER)
                repository.log(chatId, group.title, "UNBAN", "رفع الحظر عن $tname", tid, tname)
                api.sendMessage(token, chatId, "تم رفع الحظر عن ${engine.userMention(tid, tname)}.", replyToMessageId = msgId)
                return true
            }
        }
        if (text.startsWith("طرد")) {
            target?.let { (tid, tname, _) ->
                engine.applyPunishment(token, group, tid, tname, "kick", 0, "بأمر المشرف $userName")
                return true
            }
        }
        if (text.startsWith("كتم")) {
            val mins = text.split(Regex("\\s+")).firstNotNullOfOrNull { it.toIntOrNull() } ?: 60
            target?.let { (tid, tname, _) ->
                engine.applyPunishment(token, group, tid, tname, "mute", mins, "بأمر المشرف $userName")
                return true
            }
        }
        if (text.startsWith("الغاء كتم") || text.startsWith("إلغاء كتم") || text.startsWith("فك كتم")) {
            target?.let { (tid, tname, _) ->
                api.restrictChatMember(token, chatId, tid, canSendMessages = true)
                repository.setRole(chatId, tid, tname, "", BotRole.MEMBER)
                repository.log(chatId, group.title, "UNMUTE", "إلغاء كتم $tname", tid, tname)
                api.sendMessage(token, chatId, "تم إلغاء كتم ${engine.userMention(tid, tname)}.", replyToMessageId = msgId)
                return true
            }
        }
        if (text.startsWith("تحذير") || text.startsWith("انذار") || text.startsWith("إنذار")) {
            target?.let { (tid, tname, _) ->
                engine.applyPunishment(token, group, tid, tname, "warn", 0, "مخالفة القوانين")
                return true
            }
        }
        if (text.startsWith("مسح التحذيرات") || text.startsWith("مسح الانذارات")) {
            target?.let { (tid, tname, _) ->
                repository.clearWarnings(chatId, tid)
                api.sendMessage(token, chatId, "تم تصفير تحذيرات ${engine.userMention(tid, tname)}.", replyToMessageId = msgId)
                return true
            }
        }

        // Ranks
        if (text == "رفع مميز" || text == "تنزيل مميز") {
            target?.let { (tid, tname, tuser) ->
                val newRole = if (text.startsWith("رفع")) BotRole.VIP else BotRole.MEMBER
                repository.setRole(chatId, tid, tname, tuser, newRole)
                api.sendMessage(token, chatId, "تم تغيير رتبة ${engine.userMention(tid, tname)} إلى <b>${newRole.labelAr}</b>.", replyToMessageId = msgId)
                return true
            }
        }
        if ((text == "رفع ادمن" || text == "رفع أدمن" || text == "تنزيل ادمن" || text == "تنزيل أدمن") && role.level >= BotRole.OWNER.level) {
            target?.let { (tid, tname, tuser) ->
                val promote = text.startsWith("رفع")
                api.promoteChatMember(token, chatId, tid, promote)
                engine.invalidateAdminCache(chatId)
                repository.setRole(chatId, tid, tname, tuser, if (promote) BotRole.ADMIN else BotRole.MEMBER)
                api.sendMessage(token, chatId, "تم ${if (promote) "ترقية" else "تنزيل"} ${engine.userMention(tid, tname)}.", replyToMessageId = msgId)
                return true
            }
        }
        if ((text == "رفع مالك" || text == "تنزيل مالك") && role.level >= BotRole.GLOBAL_DEV.level) {
            target?.let { (tid, tname, tuser) ->
                val up = text.startsWith("رفع")
                repository.setRole(chatId, tid, tname, tuser, if (up) BotRole.OWNER else BotRole.MEMBER)
                api.sendMessage(token, chatId, "تم تحديث رتبة ${engine.userMention(tid, tname)} إلى <b>${if (up) BotRole.OWNER.labelAr else "عضو"}</b>.", replyToMessageId = msgId)
                return true
            }
        }
        if ((text == "رفع مطور" || text == "تنزيل مطور") && role == BotRole.PRIMARY_OWNER) {
            target?.let { (tid, tname, _) ->
                if (text.startsWith("رفع")) repository.addGlobalDev(tid, tname) else repository.removeGlobalDev(tid)
                api.sendMessage(token, chatId, "تم تحديث قائمة المطورين العامين.", replyToMessageId = msgId)
                return true
            }
        }

        // Dynamic Lock/Unlock Arabic commands
        if (text.startsWith("قفل ") || text.startsWith("فتح ")) {
            val lock = text.startsWith("قفل ")
            val item = text.substringAfter(" ").trim()
            val updated = applyLockByName(group, item, lock)
            if (updated != null) {
                repository.saveGroup(updated)
                repository.log(chatId, group.title, "LOCK", "${if (lock) "قفل" else "فتح"} $item", userId, userName)
                api.sendMessage(token, chatId, "تم <b>${if (lock) "قفل" else "فتح"} $item</b> في هذه المجموعة.", replyToMessageId = msgId)
                return true
            }
        }

        // Banned words
        if (text.startsWith("منع ")) {
            val word = text.removePrefix("منع ").trim()
            if (word.isNotEmpty()) {
                repository.addBannedWord(chatId, word, "delete")
                api.sendMessage(token, chatId, "تم إضافة <code>${TelegramKeyboardBuilder.escapeHtml(word)}</code> إلى قائمة المنع لهذه المجموعة.", replyToMessageId = msgId)
                return true
            }
        }
        if (text.startsWith("الغاء منع ") || text.startsWith("إلغاء منع ")) {
            val word = text.substringAfter("منع ").trim()
            repository.removeBannedWord(chatId, word)
            api.sendMessage(token, chatId, "تم حذف <code>${TelegramKeyboardBuilder.escapeHtml(word)}</code> من قائمة المنع.", replyToMessageId = msgId)
            return true
        }

        // Custom replies: "اضف رد مرحبا => أهلاً بك"
        if (text.startsWith("اضف رد ") || text.startsWith("أضف رد ")) {
            val body = text.substringAfter("رد ").trim()
            if (body.contains("=>")) {
                val trig = body.substringBefore("=>").trim()
                val resp = body.substringAfter("=>").trim()
                if (trig.isNotEmpty() && resp.isNotEmpty()) {
                    repository.addCustomReply(chatId, trig, resp)
                    api.sendMessage(token, chatId, "تم حفظ الرد المخصص للكلمة <code>${TelegramKeyboardBuilder.escapeHtml(trig)}</code> في هذه المجموعة فقط.", replyToMessageId = msgId)
                    return true
                }
            }
        }
        if (text.startsWith("حذف رد ")) {
            val trig = text.removePrefix("حذف رد ").trim()
            repository.removeCustomReply(chatId, trig)
            api.sendMessage(token, chatId, "تم حذف الرد المخصص <code>${TelegramKeyboardBuilder.escapeHtml(trig)}</code>.", replyToMessageId = msgId)
            return true
        }

        // Welcome & Rules & Force Sub
        if (text.startsWith("تغيير الترحيب ")) {
            val newText = text.removePrefix("تغيير الترحيب ").trim()
            repository.saveGroup(group.copy(welcomeText = newText, welcomeEnabled = true))
            api.sendMessage(token, chatId, "تم تحديث رسالة الترحيب لهذه المجموعة بنجاح.", replyToMessageId = msgId)
            return true
        }
        if (text.startsWith("تغيير القوانين ")) {
            val newText = text.removePrefix("تغيير القوانين ").trim()
            repository.saveGroup(group.copy(rulesText = newText))
            api.sendMessage(token, chatId, "تم تحديث قوانين المجموعة بنجاح.", replyToMessageId = msgId)
            return true
        }
        if (text.startsWith("اشتراك ") && role.level >= BotRole.OWNER.level) {
            val ch = text.removePrefix("اشتراك ").trim()
            repository.saveGroup(group.copy(forceSubChannel = ch, forceSubEnabled = true))
            api.sendMessage(token, chatId, "تم تفعيل الاشتراك الإجباري في القناة <b>${TelegramKeyboardBuilder.escapeHtml(ch)}</b>.", replyToMessageId = msgId)
            return true
        }

        return false
    }

    suspend fun sendGroupsList(token: String, chatId: Long, replyTo: Long) {
        val groups = repository.getAllGroupsOnce()
        val body = if (groups.isEmpty()) "لا توجد مجموعات مضافة حالياً."
        else groups.mapIndexed { idx, g ->
            "${idx + 1}. <b>${TelegramKeyboardBuilder.escapeHtml(g.title)}</b>\n   الآيدي: <code>${g.chatId}</code> | المخالفات: ${g.totalBlockedActions}"
        }.joinToString("\n")
        api.sendMessage(token, chatId, "<b>المجموعات والقنوات المربوطة (${groups.size}):</b>\n━━━━━━━━━━━━━━━━\n$body", replyToMessageId = replyTo)
    }

    suspend fun broadcast(token: String, sourceChatId: Long, replyTo: Long, message: String) {
        val groups = repository.getAllGroupsOnce()
        var ok = 0
        groups.forEach { g ->
            val res = api.sendMessage(token, g.chatId, "<b>إعلان عام</b>\n━━━━━━━━━━━━━━━━\n${TelegramKeyboardBuilder.escapeHtml(message)}")
            if (res is ApiResult.Success) ok++
        }
        api.sendMessage(token, sourceChatId, "تم إرسال الإذاعة إلى <b>$ok</b> من أصل <b>${groups.size}</b> مجموعة.", replyToMessageId = replyTo)
    }

    private fun resolveTarget(replyUser: JSONObject?, text: String): Triple<Long, String, String>? {
        if (replyUser != null) {
            return Triple(
                replyUser.optLong("id"),
                replyUser.optString("first_name", "عضو"),
                replyUser.optString("username", "")
            )
        }
        val numericId = text.split(Regex("\\s+")).firstNotNullOfOrNull { it.toLongOrNull() }
        if (numericId != null && numericId > 10000L) {
            return Triple(numericId, "المستخدم $numericId", "")
        }
        return null
    }

    private fun applyLockByName(g: GroupConfigEntity, name: String, lock: Boolean): GroupConfigEntity? = when (name) {
        "الروابط", "روابط" -> g.copy(lockLinks = lock)
        "المعرفات", "معرفات" -> g.copy(lockUsernames = lock)
        "التوجيه", "توجيه" -> g.copy(lockForward = lock)
        "الصور", "صور" -> g.copy(lockPhotos = lock)
        "الفيديو", "فيديو" -> g.copy(lockVideos = lock)
        "الملصقات", "ملصقات" -> g.copy(lockStickers = lock)
        "المتحركات", "متحركات" -> g.copy(lockAnimations = lock)
        "البصمات", "بصمات" -> g.copy(lockVoice = lock)
        "الصوتيات", "صوتيات" -> g.copy(lockAudio = lock)
        "الملفات", "ملفات" -> g.copy(lockDocuments = lock)
        "جهات الاتصال" -> g.copy(lockContacts = lock)
        "الموقع", "موقع" -> g.copy(lockLocation = lock)
        "الاستفتاء", "الاستفتاءات" -> g.copy(lockPolls = lock)
        "الألعاب", "الالعاب" -> g.copy(lockGames = lock)
        "الإنلاين", "الانلاين" -> g.copy(lockInlineBots = lock)
        "الهاشتاق", "الهاشتاقات" -> g.copy(lockHashtags = lock)
        "التعديل", "تعديل" -> g.copy(lockEdits = lock)
        "البوتات", "بوتات" -> g.copy(lockBots = lock)
        "الكلايش", "كلايش" -> g.copy(lockLongMessages = lock)
        "الدردشة", "الدردشه" -> g.copy(lockAllChat = lock)
        "الدخول" -> g.copy(lockJoinService = lock)
        "المغادرة" -> g.copy(lockLeaveService = lock)
        "الإنجليزية", "الانجليزية" -> g.copy(lockEnglish = lock)
        "الأرقام", "الارقام" -> g.copy(lockNumbers = lock)
        "المخفي" -> g.copy(lockSpoiler = lock)
        else -> null
    }
}
