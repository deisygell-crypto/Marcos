package com.example.guardbot.telegram

import com.example.guardbot.data.BotPrefsStore
import com.example.guardbot.data.BotRole
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.data.GuardRepository
import org.json.JSONObject

class BotCallbackHandler(
    private val engine: ProtectionEngine,
    private val api: TelegramApiClient,
    private val repository: GuardRepository,
    private val prefsStore: BotPrefsStore
) {
    suspend fun handle(
        cb: JSONObject,
        token: String,
        ownerId: Long,
        botId: Long,
        botUsername: String
    ) {
        val cbId = cb.optString("id")
        val data = cb.optString("data", "")
        val from = cb.optJSONObject("from") ?: return
        val userId = from.optLong("id")
        val userName = from.optString("first_name", "عضو")
        val username = from.optString("username", "")
        val msg = cb.optJSONObject("message") ?: return
        val chatId = msg.optJSONObject("chat")?.optLong("id") ?: return
        val messageId = msg.optLong("message_id")
        val isPhotoMsg = msg.has("photo")

        // Private menu callbacks
        if (data.startsWith("pm:")) {
            if (data == "pm:check_sub") {
                engine.invalidateForceSubCache(userId)
                val ok = engine.checkGlobalForceSub(token, userId, ownerId, bypassCache = true)
                if (ok) {
                    api.answerCallbackQuery(token, cbId, "تم التحقق من اشتراكك! يعمل البوت الآن.")
                    api.deleteMessage(token, chatId, messageId)
                    engine.sendWelcomePrivate(token, chatId, userName, botUsername)
                } else {
                    api.answerCallbackQuery(token, cbId, "لم يتم العثور على اشتراكك في القناة بعد! اشترك أولاً ثم حاول مجدداً.", showAlert = true)
                }
                return
            }
            if (!engine.checkGlobalForceSub(token, userId, ownerId)) {
                api.answerCallbackQuery(token, cbId, "يجب الاشتراك في قناة البوت أولاً لتفعيل الأزرار!", showAlert = true)
                return
            }
            handlePrivateCallback(cbId, data, token, chatId, messageId, isPhotoMsg, botUsername)
            return
        }

        // Captcha button (strictly for that newly joined member in THAT group)
        if (data.startsWith("cap:")) {
            val parts = data.split(":")
            val targetChatId = parts.getOrNull(1)?.toLongOrNull() ?: return
            val targetUserId = parts.getOrNull(2)?.toLongOrNull() ?: 0L
            if (targetChatId != chatId) {
                api.answerCallbackQuery(token, cbId, "زر غير صالح لهذه المجموعة.", showAlert = true)
                return
            }
            if (userId != targetUserId) {
                api.answerCallbackQuery(token, cbId, "هذا الزر مخصص للعضو الجديد فقط!", showAlert = true)
                return
            }
            engine.clearPendingCaptcha(targetChatId, userId)
            api.restrictChatMember(token, targetChatId, userId, canSendMessages = true)
            api.deleteMessage(token, targetChatId, messageId)
            api.answerCallbackQuery(token, cbId, "تم التحقق بنجاح! أهلاً بك.")
            val g = repository.getGroup(targetChatId)
            if (g != null && g.welcomeEnabled) {
                engine.sendGroupWelcome(token, g, userId, userName, username)
            }
            return
        }

        // Global Force-Sub verification button inside a group
        if (data.startsWith("gsub:")) {
            val parts = data.split(":")
            val targetChatId = parts.getOrNull(1)?.toLongOrNull() ?: return
            if (targetChatId != chatId) {
                api.answerCallbackQuery(token, cbId, "زر غير صالح لهذه المجموعة.", showAlert = true)
                return
            }
            val role = engine.resolveEffectiveRole(token, chatId, userId, ownerId)
            if (role.level < BotRole.ADMIN.level) {
                api.answerCallbackQuery(token, cbId, "هذا الزر مخصص لمدير المجموعة والمشرفين فقط!", showAlert = true)
                return
            }
            engine.invalidateForceSubCache(userId)
            val ok = engine.checkGlobalForceSub(token, userId, ownerId, bypassCache = true)
            if (!ok) {
                api.answerCallbackQuery(token, cbId, "لم تشترك في قناة البوت بعد! اشترك أولاً ثم اضغط هنا.", showAlert = true)
                return
            }
            val group = repository.getGroup(chatId) ?: return
            val updated = group.copy(isActivated = true, activatedByUserId = userId)
            repository.saveGroup(updated)
            repository.log(chatId, updated.title, "SYSTEM", "تم التحقق من الاشتراك وتفعيل الحماية بواسطة $userName", userId, userName)
            api.answerCallbackQuery(token, cbId, "تم التحقق وتفعيل البوت في هذه المجموعة بنجاح!")
            editOrSend(
                token,
                chatId,
                messageId,
                isPhotoMsg,
                TelegramKeyboardBuilder.mainPanelText(updated),
                TelegramKeyboardBuilder.mainPanelKeyboard(updated)
            )
            return
        }

        // Public buttons attached to welcome photo — respect strict adminOnlyCommands
        if (data.startsWith("pub:")) {
            val parts = data.split(":")
            val targetChatId = parts.getOrNull(1)?.toLongOrNull() ?: chatId
            if (targetChatId != chatId) {
                api.answerCallbackQuery(token, cbId, "زر غير صالح لهذه المجموعة.", showAlert = true)
                return
            }
            val action = parts.getOrNull(2) ?: "rules"
            val g = repository.getGroup(targetChatId) ?: return
            if (action == "rules") {
                api.answerCallbackQuery(token, cbId, g.rulesText.take(195), showAlert = true)
            } else {
                val role = engine.resolveEffectiveRole(token, chatId, userId, ownerId)
                if (g.adminOnlyCommands && role.level < BotRole.ADMIN.level) {
                    api.answerCallbackQuery(token, cbId, "الأوامر والتحكم مخصص لمدير المجموعة والمشرفين فقط!", showAlert = true)
                    return
                }
                api.answerCallbackQuery(token, cbId, "تم فتح الأوامر")
                engine.sendBotPhotoMessage(
                    token = token,
                    chatId = chatId,
                    caption = TelegramKeyboardBuilder.helpSectionText("main"),
                    keyboard = TelegramKeyboardBuilder.helpMenuKeyboard(targetChatId)
                )
            }
            return
        }

        // Admin-only group control callbacks with STRICT per-group isolation
        val parts = data.split(":")
        val prefix = parts.getOrNull(0) ?: return
        val targetChatId = parts.getOrNull(1)?.toLongOrNull() ?: return
        if (targetChatId != chatId) {
            api.answerCallbackQuery(token, cbId, "عذراً: كل مجموعة معزولة ولا يمكن التحكم بها من مجموعة أخرى.", showAlert = true)
            return
        }

        val role = engine.resolveEffectiveRole(token, targetChatId, userId, ownerId)
        if (role.level < BotRole.ADMIN.level) {
            api.answerCallbackQuery(token, cbId, "هذا البوت مخصص لمدير المجموعة والمشرفين فقط!", showAlert = true)
            return
        }

        if (!engine.checkGlobalForceSub(token, userId, ownerId)) {
            api.answerCallbackQuery(token, cbId, "يجب الاشتراك في قناة البوت أولاً لاستخدام لوحة التحكم!", showAlert = true)
            val g = repository.getGroup(targetChatId)
            if (g != null) engine.sendGroupForceSubGate(token, chatId, g.title, userId, userName)
            return
        }

        val group = repository.getGroup(targetChatId)
        if (group == null) {
            api.answerCallbackQuery(token, cbId, "المجموعة غير مسجلة.", showAlert = true)
            return
        }

        when (prefix) {
            "p" -> handlePanelNav(cbId, parts.getOrNull(2) ?: "main", group, token, chatId, messageId, isPhotoMsg)
            "l" -> handleLockToggle(cbId, parts.getOrNull(2).orEmpty(), parts.getOrNull(3) ?: "locks1", group, token, chatId, messageId, isPhotoMsg)
            "f" -> handleFloodAction(cbId, parts, group, token, chatId, messageId, isPhotoMsg)
            "w" -> handleWarnAction(cbId, parts, group, token, chatId, messageId, isPhotoMsg)
            "wc" -> handleWelcomeAction(cbId, parts.getOrNull(2).orEmpty(), group, userId, userName, username, token, chatId, messageId, isPhotoMsg)
            "fs" -> {
                val op = parts.getOrNull(2).orEmpty()
                val nextEnabled = when (op) {
                    "on" -> true
                    "off" -> false
                    else -> !group.forceSubEnabled
                }
                val updated = group.copy(forceSubEnabled = nextEnabled)
                repository.saveGroup(updated)
                api.answerCallbackQuery(token, cbId, if (updated.forceSubEnabled) "🟢 تم تفعيل الاشتراك الإجباري" else "🔴 تم تعطيل الاشتراك الإجباري")
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.forceSubText(updated), TelegramKeyboardBuilder.forceSubKeyboard(updated))
            }
            "fl" -> handleFiltersAction(cbId, parts.getOrNull(2).orEmpty(), group, token, chatId, messageId, isPhotoMsg)
            "h" -> {
                val sec = parts.getOrNull(2) ?: "main"
                api.answerCallbackQuery(token, cbId)
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.helpSectionText(sec), TelegramKeyboardBuilder.helpMenuKeyboard(targetChatId))
            }
            else -> api.answerCallbackQuery(token, cbId)
        }
    }

    private suspend fun handlePrivateCallback(
        cbId: String,
        data: String,
        token: String,
        chatId: Long,
        messageId: Long,
        isPhotoMsg: Boolean,
        botUsername: String
    ) {
        api.answerCallbackQuery(token, cbId)
        when {
            data == "pm:home" -> {
                val prefs = prefsStore.getSnapshot()
                val text = "🛡 <b>لوحة درع تلجرام الرئيسية</b>\n━━━━━━━━━━━━━━━━━━━━\nأضف البوت إلى مجموعاتك أو قنواتك وارفعني مشرفاً للبدء الفوري."
                val kb = TelegramKeyboardBuilder.privateStartKeyboard(botUsername, prefs.welcomeDefaultChannelUrl)
                if (isPhotoMsg) api.editMessageCaption(token, chatId, messageId, text, keyboard = kb)
                else api.editMessageText(token, chatId, messageId, text, keyboard = kb)
            }
            data == "pm:status" -> {
                val groups = repository.getAllGroupsOnce()
                val totalBlocked = groups.sumOf { it.totalBlockedActions }
                val totalMsgs = groups.sumOf { it.totalMessagesProcessed }
                val text = buildString {
                    appendLine("⚡ <b>حالة نظام الحماية</b>")
                    appendLine("━━━━━━━━━━━━━━━━━━━━")
                    appendLine("🟢 الحالة: <b>متصل ويعمل بسرعة عالية</b>")
                    appendLine("👥 عدد المجموعات والقنوات: <b>${groups.size}</b>")
                    appendLine("📩 إجمالي الرسائل المفحوصة: <b>$totalMsgs</b>")
                    appendLine("🚫 المخالفات التي تم صدّها: <b>$totalBlocked</b>")
                    append("🔒 العزل: <b>100% لكل مجموعة قاعدة بيانات مستقلة</b>")
                }
                val kb = listOf(listOf(InlineButton("🏠 رجوع للقائمة", callbackData = "pm:home")))
                if (isPhotoMsg) api.editMessageCaption(token, chatId, messageId, text, keyboard = kb)
                else api.editMessageText(token, chatId, messageId, text, keyboard = kb)
            }
            data == "pm:features" -> {
                val text = """
                    🛡 <b>أهم مميزات درع تلجرام</b>
                    ━━━━━━━━━━━━━━━━━━━━
                    • 🔒 <b>عزل تام لكل مجموعة:</b> لا تتداخل الأوامر ولا الردود ولا الأقفال أبداً.
                    • ⚙️ <b>+24 قفل حماية فوري:</b> روابط، معرفات، توجيه، صور، فيديو، ملصقات، بصمات، بوتات، كلايش.
                    • 👋 <b>ترحيب احترافي بالصورة:</b> مع أزرار قوانين مخصصة وكابتشا ضد الحسابات الوهمية.
                    • ⚡ <b>مانع فلود وتكرار ذكي:</b> عقوبة تلقائية (حذف/تحذير/كتم/طرد/حظر).
                    • 📢 <b>اشتراك إجباري وردود مخصصة:</b> لكل جروب قائمة ردود وكلمات ممنوعة مستقلة.
                    • 🎮 <b>تحكم مزدوج:</b> من داخل التطبيق أو عبر أزرار تلجرام مباشرة!
                """.trimIndent()
                val kb = listOf(listOf(InlineButton("🏠 رجوع للقائمة", callbackData = "pm:home")))
                if (isPhotoMsg) api.editMessageCaption(token, chatId, messageId, text, keyboard = kb)
                else api.editMessageText(token, chatId, messageId, text, keyboard = kb)
            }
            data.startsWith("pm:help:") -> {
                val sec = data.removePrefix("pm:help:")
                val text = TelegramKeyboardBuilder.helpSectionText(sec)
                val kb = TelegramKeyboardBuilder.helpMenuKeyboard(null)
                if (isPhotoMsg) api.editMessageCaption(token, chatId, messageId, text, keyboard = kb)
                else api.editMessageText(token, chatId, messageId, text, keyboard = kb)
            }
        }
    }

    private suspend fun handlePanelNav(
        cbId: String,
        dest: String,
        g: GroupConfigEntity,
        token: String,
        chatId: Long,
        messageId: Long,
        isPhotoMsg: Boolean
    ) {
        when (dest) {
            "close" -> {
                api.answerCallbackQuery(token, cbId, "تم إغلاق اللوحة")
                api.deleteMessage(token, chatId, messageId)
            }
            "enable_active" -> {
                val updated = g.copy(isActivated = true)
                repository.saveGroup(updated)
                repository.log(g.chatId, g.title, "LOCK", "تفعيل الحماية بالأزرار")
                api.answerCallbackQuery(token, cbId, "🟢 تم تفعيل البوت والحماية في هذه المجموعة")
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.mainPanelText(updated), TelegramKeyboardBuilder.mainPanelKeyboard(updated))
            }
            "disable_active" -> {
                val updated = g.copy(isActivated = false)
                repository.saveGroup(updated)
                repository.log(g.chatId, g.title, "LOCK", "تعطيل الحماية بالأزرار")
                api.answerCallbackQuery(token, cbId, "🔴 تم تعطيل البوت والحماية مؤقتاً")
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.mainPanelText(updated), TelegramKeyboardBuilder.mainPanelKeyboard(updated))
            }
            "toggle_active" -> {
                val updated = g.copy(isActivated = !g.isActivated)
                repository.saveGroup(updated)
                repository.log(g.chatId, g.title, "LOCK", if (updated.isActivated) "تفعيل الحماية بالأزرار" else "تعطيل الحماية بالأزرار")
                api.answerCallbackQuery(token, cbId, if (updated.isActivated) "🟢 تم تفعيل الحماية" else "🔴 تم تعطيل الحماية")
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.mainPanelText(updated), TelegramKeyboardBuilder.mainPanelKeyboard(updated))
            }
            "locks1" -> {
                api.answerCallbackQuery(token, cbId)
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.locksPage1Text(g), TelegramKeyboardBuilder.locksPage1Keyboard(g))
            }
            "locks2" -> {
                api.answerCallbackQuery(token, cbId)
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.locksPage2Text(g), TelegramKeyboardBuilder.locksPage2Keyboard(g))
            }
            "flood" -> {
                api.answerCallbackQuery(token, cbId)
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.floodText(g), TelegramKeyboardBuilder.floodKeyboard(g))
            }
            "warns" -> {
                api.answerCallbackQuery(token, cbId)
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.warnsText(g), TelegramKeyboardBuilder.warnsKeyboard(g))
            }
            "welcome" -> {
                api.answerCallbackQuery(token, cbId)
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.welcomeText(g), TelegramKeyboardBuilder.welcomeKeyboard(g))
            }
            "forcesub" -> {
                api.answerCallbackQuery(token, cbId)
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.forceSubText(g), TelegramKeyboardBuilder.forceSubKeyboard(g))
            }
            "filters" -> {
                api.answerCallbackQuery(token, cbId)
                val bw = repository.getBannedWords(g.chatId).size
                val cr = repository.getCustomReplies(g.chatId).size
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.filtersText(g, bw, cr), TelegramKeyboardBuilder.filtersKeyboard(g))
            }
            "help" -> {
                api.answerCallbackQuery(token, cbId)
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.helpSectionText("main"), TelegramKeyboardBuilder.helpMenuKeyboard(g.chatId))
            }
            "lock_all" -> {
                val updated = g.copy(lockAllChat = true)
                repository.saveGroup(updated)
                api.setChatAllPermissions(token, g.chatId, canSend = false)
                repository.log(g.chatId, g.title, "LOCK", "قفل الدردشة بالكامل عبر الأزرار")
                api.answerCallbackQuery(token, cbId, "تم قفل الدردشة بالكامل")
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.mainPanelText(updated), TelegramKeyboardBuilder.mainPanelKeyboard(updated))
            }
            "unlock_all" -> {
                val updated = g.copy(lockAllChat = false)
                repository.saveGroup(updated)
                api.setChatAllPermissions(token, g.chatId, canSend = true)
                repository.log(g.chatId, g.title, "LOCK", "فتح الدردشة بالكامل عبر الأزرار")
                api.answerCallbackQuery(token, cbId, "تم فتح الدردشة")
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.mainPanelText(updated), TelegramKeyboardBuilder.mainPanelKeyboard(updated))
            }
            else -> {
                api.answerCallbackQuery(token, cbId, "تم التحديث")
                editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.mainPanelText(g), TelegramKeyboardBuilder.mainPanelKeyboard(g))
            }
        }
    }

    private suspend fun handleLockToggle(
        cbId: String,
        field: String,
        page: String,
        g: GroupConfigEntity,
        token: String,
        chatId: Long,
        messageId: Long,
        isPhotoMsg: Boolean
    ) {
        val updated = when (field) {
            "links" -> g.copy(lockLinks = !g.lockLinks)
            "usernames" -> g.copy(lockUsernames = !g.lockUsernames)
            "forward" -> g.copy(lockForward = !g.lockForward)
            "photos" -> g.copy(lockPhotos = !g.lockPhotos)
            "videos" -> g.copy(lockVideos = !g.lockVideos)
            "stickers" -> g.copy(lockStickers = !g.lockStickers)
            "animations" -> g.copy(lockAnimations = !g.lockAnimations)
            "voice" -> g.copy(lockVoice = !g.lockVoice)
            "audio" -> g.copy(lockAudio = !g.lockAudio)
            "documents" -> g.copy(lockDocuments = !g.lockDocuments)
            "contacts" -> g.copy(lockContacts = !g.lockContacts)
            "location" -> g.copy(lockLocation = !g.lockLocation)
            "allchat" -> g.copy(lockAllChat = !g.lockAllChat).also { api.setChatAllPermissions(token, g.chatId, !it.lockAllChat) }
            "bots" -> g.copy(lockBots = !g.lockBots)
            "edits" -> g.copy(lockEdits = !g.lockEdits)
            "hashtags" -> g.copy(lockHashtags = !g.lockHashtags)
            "polls" -> g.copy(lockPolls = !g.lockPolls)
            "games" -> g.copy(lockGames = !g.lockGames)
            "long" -> g.copy(lockLongMessages = !g.lockLongMessages)
            "inline" -> g.copy(lockInlineBots = !g.lockInlineBots)
            "english" -> g.copy(lockEnglish = !g.lockEnglish)
            "numbers" -> g.copy(lockNumbers = !g.lockNumbers)
            "join" -> g.copy(lockJoinService = !g.lockJoinService)
            "leave" -> g.copy(lockLeaveService = !g.lockLeaveService)
            "spoiler" -> g.copy(lockSpoiler = !g.lockSpoiler)
            else -> g
        }
        repository.saveGroup(updated)
        api.answerCallbackQuery(token, cbId, "تم تحديث القفل لهذه المجموعة")
        if (page == "locks2") {
            editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.locksPage2Text(updated), TelegramKeyboardBuilder.locksPage2Keyboard(updated))
        } else {
            editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.locksPage1Text(updated), TelegramKeyboardBuilder.locksPage1Keyboard(updated))
        }
    }

    private suspend fun handleFloodAction(
        cbId: String,
        parts: List<String>,
        g: GroupConfigEntity,
        token: String,
        chatId: Long,
        messageId: Long,
        isPhotoMsg: Boolean
    ) {
        val op = parts.getOrNull(2) ?: ""
        val arg = parts.getOrNull(3) ?: ""
        val updated = when (op) {
            "flood_on" -> g.copy(antiFloodEnabled = true)
            "flood_off" -> g.copy(antiFloodEnabled = false)
            "dup_on" -> g.copy(antiDuplicateEnabled = true)
            "dup_off" -> g.copy(antiDuplicateEnabled = false)
            "toggle" -> g.copy(antiFloodEnabled = !g.antiFloodEnabled)
            "max" -> g.copy(floodMaxMessages = arg.toIntOrNull() ?: g.floodMaxMessages)
            "act" -> g.copy(floodAction = arg.ifBlank { g.floodAction })
            else -> g
        }
        val toast = when (op) {
            "flood_on" -> "🟢 تم تفعيل مانع الفلود"
            "flood_off" -> "🔴 تم تعطيل مانع الفلود"
            "dup_on" -> "🟢 تم تفعيل منع تكرار الرسائل"
            "dup_off" -> "🔴 تم تعطيل منع تكرار الرسائل"
            else -> "تم تحديث إعدادات منع التكرار والفلود"
        }
        repository.saveGroup(updated)
        api.answerCallbackQuery(token, cbId, toast)
        editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.floodText(updated), TelegramKeyboardBuilder.floodKeyboard(updated))
    }

    private suspend fun handleWarnAction(
        cbId: String,
        parts: List<String>,
        g: GroupConfigEntity,
        token: String,
        chatId: Long,
        messageId: Long,
        isPhotoMsg: Boolean
    ) {
        val op = parts.getOrNull(2) ?: ""
        val arg = parts.getOrNull(3) ?: ""
        val updated = when (op) {
            "max" -> g.copy(maxWarnings = arg.toIntOrNull() ?: g.maxWarnings)
            "act" -> g.copy(warnAction = arg.ifBlank { g.warnAction })
            else -> g
        }
        repository.saveGroup(updated)
        api.answerCallbackQuery(token, cbId, "تم تحديث نظام التحذيرات")
        editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.warnsText(updated), TelegramKeyboardBuilder.warnsKeyboard(updated))
    }

    private suspend fun handleWelcomeAction(
        cbId: String,
        op: String,
        g: GroupConfigEntity,
        userId: Long,
        userName: String,
        username: String,
        token: String,
        chatId: Long,
        messageId: Long,
        isPhotoMsg: Boolean
    ) {
        if (op == "preview") {
            api.answerCallbackQuery(token, cbId, "جاري إرسال معاينة الترحيب...")
            engine.sendGroupWelcome(token, g, userId, userName, username)
            return
        }
        val updated = when (op) {
            "welcome_on" -> g.copy(welcomeEnabled = true)
            "welcome_off" -> g.copy(welcomeEnabled = false)
            "toggle_welcome" -> g.copy(welcomeEnabled = !g.welcomeEnabled)
            "toggle_photo" -> g.copy(welcomeWithPhoto = !g.welcomeWithPhoto)
            "toggle_farewell" -> g.copy(farewellEnabled = !g.farewellEnabled)
            "toggle_captcha" -> g.copy(captchaEnabled = !g.captchaEnabled)
            else -> g
        }
        val toast = when (op) {
            "welcome_on" -> "🟢 تم تفعيل الترحيب"
            "welcome_off" -> "🔴 تم تعطيل الترحيب"
            else -> "تم تحديث إعدادات الترحيب"
        }
        repository.saveGroup(updated)
        api.answerCallbackQuery(token, cbId, toast)
        editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.welcomeText(updated), TelegramKeyboardBuilder.welcomeKeyboard(updated))
    }

    private suspend fun handleFiltersAction(
        cbId: String,
        op: String,
        g: GroupConfigEntity,
        token: String,
        chatId: Long,
        messageId: Long,
        isPhotoMsg: Boolean
    ) {
        val updated = when (op) {
            "toggle_words" -> g.copy(bannedWordsEnabled = !g.bannedWordsEnabled)
            "toggle_replies" -> g.copy(autoRepliesEnabled = !g.autoRepliesEnabled)
            "toggle_delcmd" -> g.copy(deleteCommandMessages = !g.deleteCommandMessages)
            "toggle_silent" -> g.copy(silentMode = !g.silentMode)
            "toggle_adminonly" -> g.copy(adminOnlyCommands = !g.adminOnlyCommands)
            else -> g
        }
        repository.saveGroup(updated)
        val bw = repository.getBannedWords(g.chatId).size
        val cr = repository.getCustomReplies(g.chatId).size
        api.answerCallbackQuery(token, cbId, "تم التحديث")
        editOrSend(token, chatId, messageId, isPhotoMsg, TelegramKeyboardBuilder.filtersText(updated, bw, cr), TelegramKeyboardBuilder.filtersKeyboard(updated))
    }

    private suspend fun editOrSend(
        token: String,
        chatId: Long,
        messageId: Long,
        isPhotoMsg: Boolean,
        text: String,
        keyboard: List<List<InlineButton>>
    ) {
        val res = if (isPhotoMsg) {
            api.editMessageCaption(token, chatId, messageId, text.take(1024), keyboard = keyboard)
        } else {
            api.editMessageText(token, chatId, messageId, text, keyboard = keyboard)
        }
        // If Telegram rejects caption/text mismatch, retry with the opposite method
        if (res is ApiResult.Error) {
            val desc = res.message.lowercase()
            if (!desc.contains("not modified")) {
                if (isPhotoMsg) api.editMessageText(token, chatId, messageId, text, keyboard = keyboard)
                else api.editMessageCaption(token, chatId, messageId, text.take(1024), keyboard = keyboard)
            }
        }
    }
}
