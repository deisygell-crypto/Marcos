package com.example.guardbot.telegram

import android.content.Context
import com.example.guardbot.data.BotPrefsStore
import com.example.guardbot.data.BotRole
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.data.GuardRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class ProtectionEngine(
    private val context: Context,
    private val api: TelegramApiClient,
    private val repository: GuardRepository,
    private val prefsStore: BotPrefsStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private data class GroupAdminSnapshot(
        val fetchedAtMs: Long,
        val creatorId: Long,
        val adminIds: Set<Long>
    )

    // STRICT PER-CHAT ISOLATION: each chatId gets its own Mutex so busy groups never block each other
    private val chatLocks = ConcurrentHashMap<Long, Mutex>()
    private val floodHistory = ConcurrentHashMap<String, ArrayDeque<Long>>() // "$chatId:$userId"
    private val duplicateHistory = ConcurrentHashMap<String, Pair<String, Int>>() // "$chatId:$userId" -> (lastText, repeatCount)
    private val pendingCaptcha = ConcurrentHashMap<String, Long>() // "$chatId:$userId" -> expireMs
    private val adminCache = ConcurrentHashMap<Long, GroupAdminSnapshot>() // chatId -> snapshot
    private val forceSubCache = ConcurrentHashMap<String, Pair<Long, Boolean>>() // "$channel:$userId" -> (ts, ok)
    private val recentJoinWelcomes = ConcurrentHashMap<String, Long>() // "$chatId:$userId" -> timestampMs

    private val linkRegex = Regex(
        """(?i)(https?://\S+|www\.\S+|t\.me/\S+|telegram\.me/\S+|\b[a-z0-9-]+\.(com|net|org|io|me|info|biz|ru|xyz|top|vip|site|online|app|ly|sa|eg)\b)"""
    )
    private val usernameRegex = Regex("""@[a-zA-Z0-9_]{4,}""")
    private val englishRegex = Regex("""[a-zA-Z]{3,}""")
    private val digitsRegex = Regex("""\d{6,}""")

    val commandHandler = BotCommandHandler(this, api, repository, prefsStore)
    val callbackHandler = BotCallbackHandler(this, api, repository, prefsStore)

    fun processUpdate(update: JSONObject, token: String, ownerId: Long, botId: Long, botUsername: String) {
        val chatId = extractChatId(update) ?: 0L
        scope.launch {
            val mutex = chatLocks.getOrPut(chatId) { Mutex() }
            mutex.withLock {
                runCatching {
                    dispatchUpdate(update, token, ownerId, botId, botUsername)
                }.onFailure { err ->
                    repository.log(
                        chatId = chatId,
                        chatTitle = "النظام",
                        actionType = "ERROR",
                        details = err.message ?: "خطأ غير متوقع أثناء معالجة التحديث"
                    )
                }
            }
        }
    }

    private fun extractChatId(update: JSONObject): Long? {
        return update.optJSONObject("message")?.optJSONObject("chat")?.optLong("id")
            ?: update.optJSONObject("edited_message")?.optJSONObject("chat")?.optLong("id")
            ?: update.optJSONObject("channel_post")?.optJSONObject("chat")?.optLong("id")
            ?: update.optJSONObject("edited_channel_post")?.optJSONObject("chat")?.optLong("id")
            ?: update.optJSONObject("callback_query")?.optJSONObject("message")?.optJSONObject("chat")?.optLong("id")
            ?: update.optJSONObject("my_chat_member")?.optJSONObject("chat")?.optLong("id")
            ?: update.optJSONObject("chat_member")?.optJSONObject("chat")?.optLong("id")
    }

    private suspend fun dispatchUpdate(
        update: JSONObject,
        token: String,
        ownerId: Long,
        botId: Long,
        botUsername: String
    ) {
        update.optJSONObject("callback_query")?.let { cb ->
            callbackHandler.handle(cb, token, ownerId, botId, botUsername)
            return
        }

        update.optJSONObject("my_chat_member")?.let { mcm ->
            handleMyChatMember(mcm, token, ownerId, botId, botUsername)
            return
        }

        update.optJSONObject("chat_member")?.let { cm ->
            handleChatMemberJoin(cm, token, botId)
            return
        }

        update.optJSONObject("channel_post")?.let { post ->
            handleChannelPost(post, token)
            return
        }

        val editedMsg = update.optJSONObject("edited_message")
        if (editedMsg != null) {
            handleMessage(editedMsg, isEdited = true, token = token, ownerId = ownerId, botId = botId, botUsername = botUsername)
            return
        }

        val msg = update.optJSONObject("message") ?: return
        handleMessage(msg, isEdited = false, token = token, ownerId = ownerId, botId = botId, botUsername = botUsername)
    }

    private fun shouldHandleJoinNow(chatId: Long, userId: Long): Boolean {
        val key = "$chatId:$userId"
        val now = System.currentTimeMillis()
        // Clean stale entries opportunistically
        if (recentJoinWelcomes.size > 500) {
            recentJoinWelcomes.entries.removeIf { now - it.value > 60_000L }
        }
        val prev = recentJoinWelcomes.put(key, now)
        return prev == null || now - prev > 20_000L
    }

    private suspend fun handleChatMemberJoin(cm: JSONObject, token: String, botId: Long) {
        val chat = cm.optJSONObject("chat") ?: return
        val chatId = chat.optLong("id")
        val type = chat.optString("type", "supergroup")
        if (type == "private" || type == "channel") return

        val oldObj = cm.optJSONObject("old_chat_member") ?: return
        val newObj = cm.optJSONObject("new_chat_member") ?: return
        val oldStatus = oldObj.optString("status", "")
        val newStatus = newObj.optString("status", "")
        val oldIsMember = oldStatus == "member" || oldStatus == "administrator" || oldStatus == "creator" ||
            (oldStatus == "restricted" && oldObj.optBoolean("is_member", false))
        val newIsMember = newStatus == "member" ||
            (newStatus == "restricted" && newObj.optBoolean("is_member", false))

        if (oldIsMember || !newIsMember) return

        val user = newObj.optJSONObject("user") ?: return
        val memberId = user.optLong("id")
        val memberIsBot = user.optBoolean("is_bot", false)
        if (memberId == botId || memberIsBot) return

        if (!shouldHandleJoinNow(chatId, memberId)) return

        val title = chat.optString("title", "مجموعة $chatId")
        val chatUsername = chat.optString("username", "")
        val memberName = user.optString("first_name", "عضو")
        val memberUser = user.optString("username", "")
        val group = repository.getOrCreateGroup(chatId, title, chatUsername, type)

        repository.incrementJoins(chatId)
        repository.log(chatId, title, "JOIN", "انضم العضو $memberName", memberId, memberName)

        if (!group.isActivated) {
            repository.log(chatId, title, "SYSTEM", "تم تخطي الترحيب لأن الحماية معطّلة في المجموعة")
            return
        }
        if (group.captchaEnabled) {
            startCaptcha(token, group, memberId, memberName)
        } else if (group.welcomeEnabled) {
            sendGroupWelcome(token, group, memberId, memberName, memberUser)
        }
    }

    private suspend fun handleMyChatMember(
        mcm: JSONObject,
        token: String,
        ownerId: Long,
        botId: Long,
        botUsername: String
    ) {
        val chat = mcm.optJSONObject("chat") ?: return
        val chatId = chat.optLong("id")
        val type = chat.optString("type", "supergroup")
        if (type == "private") return
        val title = chat.optString("title", "مجموعة $chatId")
        val username = chat.optString("username", "")
        val newStatus = mcm.optJSONObject("new_chat_member")?.optString("status", "") ?: ""
        val adderId = mcm.optJSONObject("from")?.optLong("id") ?: 0L
        val adderName = mcm.optJSONObject("from")?.optString("first_name", "المدير") ?: "المدير"

        if (newStatus == "administrator" || newStatus == "member") {
            val group = repository.getOrCreateGroup(chatId, title, username, type)
            val countRes = api.getChatMemberCount(token, chatId)
            val memberCount = if (countRes is ApiResult.Success) countRes.data else group.memberCount
            val subOk = if (adderId != 0L) checkGlobalForceSub(token, adderId, ownerId) else true

            val updated = group.copy(
                title = title,
                username = username,
                chatType = type,
                memberCount = memberCount,
                isActivated = subOk,
                activatedByUserId = if (subOk) adderId else 0L
            )
            repository.saveGroup(updated)
            invalidateAdminCache(chatId)
            repository.log(
                chatId,
                title,
                "SYSTEM",
                if (subOk) "تمت إضافة البوت وتفعيل عزل مستقل للمجموعة" else "تمت إضافة البوت بانتظار اشتراك المدير في قناة التفعيل"
            )

            if (newStatus == "administrator" && (type == "supergroup" || type == "group")) {
                if (subOk) {
                    sendBotPhotoMessage(
                        token = token,
                        chatId = chatId,
                        caption = "🛡 <b>تم تفعيل درع تلجرام بنجاح!</b>\nتم إنشاء نظام حماية معزول تماماً لمجموعة <b>${TelegramKeyboardBuilder.escapeHtml(title)}</b>.\nمخصص لمدير المجموعة والمشرفين فقط — تحكم عبر الأزرار:",
                        keyboard = TelegramKeyboardBuilder.mainPanelKeyboard(updated)
                    )
                } else {
                    sendGroupForceSubGate(token, chatId, title, adderId, adderName)
                }
            }
        } else if (newStatus == "left" || newStatus == "kicked") {
            invalidateAdminCache(chatId)
            repository.log(chatId, title, "SYSTEM", "غادر البوت أو تم إزالته ($newStatus)")
        }
    }

    private suspend fun handleChannelPost(post: JSONObject, token: String) {
        val chat = post.optJSONObject("chat") ?: return
        val chatId = chat.optLong("id")
        val title = chat.optString("title", "قناة $chatId")
        val username = chat.optString("username", "")
        val group = repository.getOrCreateGroup(chatId, title, username, "channel")
        repository.incrementMessages(chatId)
        if (!group.isActivated) return

        val messageId = post.optLong("message_id")
        val text = post.optString("text", "") + " " + post.optString("caption", "")
        if (group.bannedWordsEnabled && text.isNotBlank()) {
            val banned = repository.getBannedWords(chatId)
            val lower = text.lowercase()
            if (banned.any { lower.contains(it.word) }) {
                api.deleteMessage(token, chatId, messageId)
                repository.incrementBlocked(chatId)
                repository.log(chatId, title, "DELETE", "حذف منشور قناة يحتوي كلمة ممنوعة")
            }
        }
    }

    private suspend fun handleMessage(
        msg: JSONObject,
        isEdited: Boolean,
        token: String,
        ownerId: Long,
        botId: Long,
        botUsername: String
    ) {
        val chat = msg.optJSONObject("chat") ?: return
        val chatId = chat.optLong("id")
        val chatType = chat.optString("type", "private")
        val messageId = msg.optLong("message_id")
        val from = msg.optJSONObject("from")
        val userId = from?.optLong("id") ?: 0L
        val firstName = from?.optString("first_name", "عضو") ?: "عضو"
        val username = from?.optString("username", "") ?: ""
        val text = msg.optString("text", "").trim()
        val caption = msg.optString("caption", "").trim()
        val combinedText = "$text $caption".trim()

        // --- Private Chat Handling ---
        if (chatType == "private") {
            // Enforce Global Force-Subscription Channel before unlocking bot menu
            val subOk = checkGlobalForceSub(token, userId, ownerId)
            if (!subOk) {
                sendPrivateForceSubGate(token, chatId, firstName)
                return
            }

            if (text.startsWith("/start") || text.startsWith("/help") || text == "الأوامر" || text == "الاوامر") {
                sendWelcomePrivate(token, chatId, firstName, botUsername)
            } else if (userId == ownerId && (text == "المجموعات" || text == "/groups")) {
                commandHandler.sendGroupsList(token, chatId, messageId)
            } else if (userId == ownerId && text.startsWith("اذاعة ")) {
                commandHandler.broadcast(token, chatId, messageId, text.removePrefix("اذاعة ").trim())
            } else {
                sendWelcomePrivate(token, chatId, firstName, botUsername)
            }
            return
        }

        // --- Group / Supergroup Processing (Strictly Isolated per chatId) ---
        val title = chat.optString("title", "مجموعة $chatId")
        val chatUsername = chat.optString("username", "")
        var group = repository.getOrCreateGroup(chatId, title, chatUsername, chatType)
        repository.incrementMessages(chatId)

        // New members joined
        msg.optJSONArray("new_chat_members")?.let { newMembers ->
            if (group.lockJoinService) {
                api.deleteMessage(token, chatId, messageId)
            }
            for (i in 0 until newMembers.length()) {
                val member = newMembers.optJSONObject(i) ?: continue
                val memberId = member.optLong("id")
                val memberIsBot = member.optBoolean("is_bot", false)
                val memberName = member.optString("first_name", "عضو")
                val memberUser = member.optString("username", "")

                if (memberId == botId) {
                    val countRes = api.getChatMemberCount(token, chatId)
                    if (countRes is ApiResult.Success) {
                        group = group.copy(memberCount = countRes.data)
                        repository.saveGroup(group)
                    }
                    sendBotPhotoMessage(
                        token = token,
                        chatId = chatId,
                        caption = "🛡 <b>شكراً لإضافتي إلى ${TelegramKeyboardBuilder.escapeHtml(title)}!</b>\nيرجى منحي صلاحيات المشرف (حذف، تقييد، حظر، تثبيت) ثم الضغط على الأزرار للتحكم الكامل:",
                        keyboard = TelegramKeyboardBuilder.mainPanelKeyboard(group)
                    )
                    repository.log(chatId, title, "SYSTEM", "تم تفعيل البوت داخل المجموعة")
                    continue
                }

                // Lock adding bots
                if (memberIsBot && group.isActivated && group.lockBots) {
                    val adderRole = resolveEffectiveRole(token, chatId, userId, ownerId)
                    if (adderRole.level < BotRole.ADMIN.level) {
                        api.banChatMember(token, chatId, memberId)
                        repository.incrementBlocked(chatId)
                        repository.log(chatId, title, "BAN", "طرد بوت تمت إضافته بواسطة $firstName", memberId, memberName)
                        if (!group.silentMode) {
                            api.sendMessage(token, chatId, "تم حظر البوت <b>${TelegramKeyboardBuilder.escapeHtml(memberName)}</b> لأن إضافة البوتات مقفولة.")
                        }
                        continue
                    }
                }

                if (!shouldHandleJoinNow(chatId, memberId)) {
                    continue
                }

                repository.incrementJoins(chatId)
                repository.log(chatId, title, "JOIN", "انضم العضو $memberName", memberId, memberName)

                // Captcha Verification or Welcome
                if (!group.isActivated) {
                    repository.log(chatId, title, "SYSTEM", "تم تخطي الترحيب لأن الحماية معطّلة في المجموعة")
                } else if (group.captchaEnabled && !memberIsBot) {
                    startCaptcha(token, group, memberId, memberName)
                } else if (group.welcomeEnabled) {
                    sendGroupWelcome(token, group, memberId, memberName, memberUser)
                }
            }
            return
        }

        // Member left service message
        msg.optJSONObject("left_chat_member")?.let { left ->
            if (group.lockLeaveService) {
                api.deleteMessage(token, chatId, messageId)
            }
            val leftName = left.optString("first_name", "عضو")
            val leftId = left.optLong("id")
            if (group.isActivated && group.farewellEnabled && leftId != botId) {
                val farewell = formatTemplate(group.farewellText, group, leftId, leftName, left.optString("username", ""))
                api.sendMessage(token, chatId, farewell)
            }
            repository.log(chatId, title, "LEAVE", "غادر العضو $leftName", leftId, leftName)
            return
        }

        // Ignore anonymous bot self messages
        if (userId == botId) return

        val role = resolveEffectiveRole(token, chatId, userId, ownerId)

        // Check Commands first (even if group is deactivated, admins can send تفعيل / لوحة)
        if (text.isNotEmpty() && !isEdited) {
            val handled = commandHandler.tryHandleCommand(
                msg = msg,
                group = group,
                userId = userId,
                userName = firstName,
                username = username,
                role = role,
                ownerId = ownerId,
                token = token,
                botUsername = botUsername
            )
            if (handled) {
                if (group.deleteCommandMessages && role.level >= BotRole.ADMIN.level) {
                    api.deleteMessage(token, chatId, messageId)
                }
                return
            }
        }

        // If group protection is paused, stop here
        if (!group.isActivated) return

        // Auto-replies (for everyone, even VIP/admins!)
        if (!isEdited && group.autoRepliesEnabled && text.isNotEmpty()) {
            val replies = repository.getCustomReplies(chatId)
            val lower = text.lowercase()
            val match = replies.firstOrNull {
                if (it.matchExact) lower == it.trigger else lower.contains(it.trigger)
            }
            if (match != null) {
                val formatted = formatTemplate(match.response, group, userId, firstName, username)
                api.sendMessage(token, chatId, formatted, replyToMessageId = messageId)
                return
            }
        }

        // VIP / Admin / Owner / Global Dev are exempt from locks & flood
        if (role.level >= BotRole.VIP.level) return

        // 1. Check Force Channel Subscription
        if (group.forceSubEnabled && group.forceSubChannel.isNotBlank() && !isEdited) {
            val subscribed = isSubscribedToChannel(token, group.forceSubChannel, userId)
            if (!subscribed) {
                api.deleteMessage(token, chatId, messageId)
                repository.incrementBlocked(chatId)
                val ch = group.forceSubChannel.removePrefix("@")
                val url = group.forceSubInviteUrl.ifBlank { "https://t.me/$ch" }
                val kb = listOf(listOf(InlineButton("اشترك في القناة الآن", url = url)))
                api.sendMessage(
                    token,
                    chatId,
                    "عذراً ${userMention(userId, firstName)}، يجب الاشتراك في القناة <b>${TelegramKeyboardBuilder.escapeHtml(group.forceSubChannel)}</b> أولاً لتتمكن من إرسال الرسائل.",
                    keyboard = kb
                )
                repository.log(chatId, title, "DELETE", "منع رسالة لعدم الاشتراك الإجباري", userId, firstName)
                return
            }
        }

        // 2. Check Anti-Flood (Rate Limit + Duplicate Repeated Text)
        if (group.antiFloodEnabled && !isEdited && checkFloodViolation(group, userId)) {
            api.deleteMessage(token, chatId, messageId)
            repository.incrementBlocked(chatId)
            applyPunishment(
                token = token,
                group = group,
                targetId = userId,
                targetName = firstName,
                action = group.floodAction,
                muteMinutes = group.floodMuteMinutes,
                reason = "مخالفة التكرار السريع والفلود"
            )
            return
        }
        if (group.antiDuplicateEnabled && !isEdited && combinedText.isNotBlank() && checkDuplicateViolation(group, userId, combinedText)) {
            api.deleteMessage(token, chatId, messageId)
            repository.incrementBlocked(chatId)
            applyPunishment(
                token = token,
                group = group,
                targetId = userId,
                targetName = firstName,
                action = group.floodAction,
                muteMinutes = group.floodMuteMinutes,
                reason = "تكرار نفس الرسالة عدة مرات"
            )
            return
        }

        // 3. Check Edited message lock
        if (isEdited && group.lockEdits) {
            api.deleteMessage(token, chatId, messageId)
            repository.incrementBlocked(chatId)
            repository.log(chatId, title, "DELETE", "حذف رسالة معدّلة", userId, firstName)
            return
        }

        // 4. Check All Chat lock (Night mode)
        if (group.lockAllChat) {
            api.deleteMessage(token, chatId, messageId)
            repository.incrementBlocked(chatId)
            return
        }

        // 5. Check Banned Words (isolated per chatId)
        if (group.bannedWordsEnabled && combinedText.isNotBlank()) {
            val bannedWords = repository.getBannedWords(chatId)
            val lower = combinedText.lowercase()
            val hit = bannedWords.firstOrNull { lower.contains(it.word) }
            if (hit != null) {
                api.deleteMessage(token, chatId, messageId)
                repository.incrementBlocked(chatId)
                applyPunishment(token, group, userId, firstName, hit.action, 30, "استخدام كلمة ممنوعة")
                return
            }
        }

        // 6. Check all 20+ Media & Content Locks
        val violationReason = detectLockViolation(msg, group, combinedText)
        if (violationReason != null) {
            api.deleteMessage(token, chatId, messageId)
            repository.incrementBlocked(chatId)
            repository.log(chatId, title, "DELETE", "$violationReason — $firstName", userId, firstName)
            if (!group.silentMode) {
                val warnMsg = "تم حذف رسالة ${userMention(userId, firstName)} — السبب: <b>$violationReason</b>"
                api.sendMessage(token, chatId, warnMsg)
            }
        }
    }

    private fun detectLockViolation(msg: JSONObject, g: GroupConfigEntity, text: String): String? {
        if (g.lockForward && (msg.has("forward_origin") || msg.has("forward_date") || msg.has("forward_from") || msg.has("forward_from_chat"))) {
            return "التوجيه مقفول"
        }
        if (g.lockPhotos && msg.has("photo")) return "الصور مقفولة"
        if (g.lockVideos && (msg.has("video") || msg.has("video_note"))) return "الفيديو مقفول"
        if (g.lockStickers && msg.has("sticker")) return "الملصقات مقفولة"
        if (g.lockAnimations && msg.has("animation")) return "المتحركات مقفولة"
        if (g.lockVoice && msg.has("voice")) return "البصمات الصوتية مقفولة"
        if (g.lockAudio && msg.has("audio")) return "الصوتيات مقفولة"
        if (g.lockDocuments && msg.has("document")) return "الملفات مقفولة"
        if (g.lockContacts && msg.has("contact")) return "جهات الاتصال مقفولة"
        if (g.lockLocation && (msg.has("location") || msg.has("venue"))) return "الموقع الجغرافي مقفول"
        if (g.lockPolls && msg.has("poll")) return "الاستفتاءات مقفولة"
        if (g.lockGames && (msg.has("game") || msg.has("dice"))) return "الألعاب مقفولة"
        if (g.lockInlineBots && msg.has("via_bot")) return "بوتات الإنلاين مقفولة"

        if (g.lockSpoiler && hasEntityType(msg, "spoiler")) return "النصوص المخفية مقفولة"
        if (g.lockHashtags && (hasEntityType(msg, "hashtag") || text.contains("#"))) return "الهاشتاقات مقفولة"
        if (g.lockLinks && (hasEntityType(msg, "url") || hasEntityType(msg, "text_link") || linkRegex.containsMatchIn(text))) {
            return "الروابط مقفولة"
        }
        if (g.lockUsernames && (hasEntityType(msg, "mention") || usernameRegex.containsMatchIn(text))) {
            return "المعرفات مقفولة"
        }
        if (g.lockLongMessages && text.length > g.maxMessageLength) return "الرسالة أطول من الحد المسموح"
        if (g.lockEnglish && englishRegex.containsMatchIn(text)) return "اللغة الإنجليزية مقفولة"
        if (g.lockNumbers && digitsRegex.containsMatchIn(text)) return "إرسال الأرقام مقفول"
        return null
    }

    private fun hasEntityType(msg: JSONObject, target: String): Boolean {
        listOf("entities", "caption_entities").forEach { key ->
            val arr = msg.optJSONArray(key) ?: return@forEach
            for (i in 0 until arr.length()) {
                if (arr.optJSONObject(i)?.optString("type") == target) return true
            }
        }
        return false
    }

    private fun checkFloodViolation(g: GroupConfigEntity, userId: Long): Boolean {
        val key = "${g.chatId}:$userId"
        val now = System.currentTimeMillis()
        val windowMs = g.floodWindowSeconds * 1000L
        val deque = floodHistory.getOrPut(key) { ArrayDeque() }
        synchronized(deque) {
            while (deque.isNotEmpty() && now - deque.first() > windowMs) {
                deque.removeFirst()
            }
            deque.addLast(now)
            if (deque.size >= g.floodMaxMessages) {
                deque.clear()
                return true
            }
        }
        return false
    }

    private suspend fun startCaptcha(token: String, group: GroupConfigEntity, userId: Long, userName: String) {
        val key = "${group.chatId}:$userId"
        val expireAt = System.currentTimeMillis() + (group.captchaTimeoutSeconds * 1000L)
        pendingCaptcha[key] = expireAt
        api.restrictChatMember(token, group.chatId, userId, canSendMessages = false, untilDateSeconds = expireAt / 1000L + 60)

        val kb = listOf(listOf(InlineButton("أنا لست بوت — تحقق الآن", callbackData = "cap:${group.chatId}:$userId")))
        val sent = api.sendMessage(
            token,
            group.chatId,
            "أهلاً بك يا ${userMention(userId, userName)}!\nللمتابعة والمشاركة في <b>${TelegramKeyboardBuilder.escapeHtml(group.title)}</b>، اضغط على زر التحقق خلال <b>${group.captchaTimeoutSeconds} ثانية</b>:",
            keyboard = kb
        )
        val captchaMsgId = if (sent is ApiResult.Success) sent.data.optLong("message_id") else 0L
        repository.log(group.chatId, group.title, "CAPTCHA", "إرسال اختبار كابتشا للعضو $userName", userId, userName)

        scope.launch {
            delay(group.captchaTimeoutSeconds * 1000L)
            val stillPending = pendingCaptcha[key]
            if (stillPending != null && stillPending == expireAt) {
                pendingCaptcha.remove(key)
                if (captchaMsgId > 0) api.deleteMessage(token, group.chatId, captchaMsgId)
                api.banChatMember(token, group.chatId, userId, untilDateSeconds = (System.currentTimeMillis() / 1000L) + 45)
                repository.log(group.chatId, group.title, "KICK", "طرد تلقائي لعدم حل الكابتشا: $userName", userId, userName)
            }
        }
    }

    fun clearPendingCaptcha(chatId: Long, userId: Long): Boolean {
        return pendingCaptcha.remove("$chatId:$userId") != null
    }

    suspend fun sendGroupWelcome(
        token: String,
        group: GroupConfigEntity,
        userId: Long,
        userName: String,
        username: String
    ) {
        val text = formatTemplate(group.welcomeText, group, userId, userName, username)
        val rows = mutableListOf<List<InlineButton>>()
        val btnRow = mutableListOf<InlineButton>()
        btnRow += InlineButton(
            group.welcomeButtonLabel.ifBlank { "قوانين المجموعة" },
            url = group.welcomeButtonUrl.takeIf { it.startsWith("http") },
            callbackData = if (group.welcomeButtonUrl.startsWith("http")) null else "pub:${group.chatId}:rules"
        )
        btnRow += InlineButton("الأوامر", callbackData = "pub:${group.chatId}:help")
        rows += btnRow

        if (group.welcomeWithPhoto) {
            val file = WelcomeAssetHelper.getWelcomePhotoFile(context, group.welcomePhotoUri)
            if (file != null && file.exists()) {
                val res = api.sendPhotoWithCache(token, group.chatId, file, text, keyboard = rows)
                if (res is ApiResult.Success) {
                    repository.log(group.chatId, group.title, "WELCOME", "إرسال ترحيب بالصورة للعضو $userName", userId, userName)
                    return
                }
                // Fallback to plain text caption if Telegram rejected HTML entities
                if (res is ApiResult.Error && res.message.contains("parse entities", ignoreCase = true)) {
                    val plain = text.replace(Regex("<[^>]+>"), "")
                    val retry = api.sendPhotoWithCache(token, group.chatId, file, plain, parseMode = "", keyboard = rows)
                    if (retry is ApiResult.Success) {
                        repository.log(group.chatId, group.title, "WELCOME", "إرسال ترحيب بالصورة للعضو $userName", userId, userName)
                        return
                    }
                }
                if (res is ApiResult.Error) {
                    repository.log(group.chatId, group.title, "ERROR", "فشل إرسال صورة الترحيب: ${res.message}", userId, userName)
                }
            }
        }
        val msgRes = api.sendMessage(token, group.chatId, text, keyboard = rows)
        if (msgRes is ApiResult.Success) {
            repository.log(group.chatId, group.title, "WELCOME", "إرسال ترحيب نصي للعضو $userName", userId, userName)
        } else if (msgRes is ApiResult.Error) {
            // Final fallback: plain text without HTML parse_mode
            val plain = text.replace(Regex("<[^>]+>"), "")
            val retry = api.sendMessage(token, group.chatId, plain, parseMode = "", keyboard = rows)
            if (retry is ApiResult.Success) {
                repository.log(group.chatId, group.title, "WELCOME", "إرسال ترحيب نصي للعضو $userName", userId, userName)
            } else {
                repository.log(group.chatId, group.title, "ERROR", "فشل إرسال الترحيب: ${msgRes.message}", userId, userName)
            }
        }
    }

    suspend fun sendBotPhotoMessage(
        token: String,
        chatId: Long,
        caption: String,
        replyToMessageId: Long? = null,
        keyboard: List<List<InlineButton>>? = null
    ): ApiResult<JSONObject> {
        val banner = WelcomeAssetHelper.getDefaultBannerFile(context)
        if (banner != null && banner.exists()) {
            val res = api.sendPhotoWithCache(
                token = token,
                chatId = chatId,
                photoFile = banner,
                caption = caption,
                replyToMessageId = replyToMessageId,
                keyboard = keyboard
            )
            if (res is ApiResult.Success) return res
        }
        return api.sendMessage(
            token = token,
            chatId = chatId,
            text = caption,
            replyToMessageId = replyToMessageId,
            keyboard = keyboard
        )
    }

    suspend fun sendWelcomePrivate(token: String, chatId: Long, firstName: String, botUsername: String) {
        val prefs = prefsStore.getSnapshot()
        val text = buildString {
            appendLine("🛡 <b>أهلاً بك يا ${TelegramKeyboardBuilder.escapeHtml(firstName)} في درع تلجرام!</b>")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("بوت حماية جروبات وقنوات تلجرام متكامل، سريع ومعزول تماماً لكل مجموعة.")
            appendLine("")
            appendLine("<b>أبرز المميزات:</b>")
            appendLine("• +24 قفل حماية فوري (روابط، معرفات، توجيه، وسائط، كلايش، بوتات)")
            appendLine("• ترحيب فخم بالصورة + أزرار + كابتشا تحقق عند الدخول")
            appendLine("• مكافحة الفلود ومنع تكرار الرسائل + نظام تحذيرات تلقائي")
            appendLine("• اشتراك إجباري في قناة + ردود مخصصة + كلمات ممنوعة")
            appendLine("• عزل تام 100% بين جميع المجموعات بدون أي تداخل!")
            appendLine("")
            append("اضغط <b>أضفني إلى مجموعتك</b> وارفعني مشرفاً للبدء فوراً.")
        }
        val kb = TelegramKeyboardBuilder.privateStartKeyboard(botUsername, prefs.welcomeDefaultChannelUrl)
        sendBotPhotoMessage(token, chatId, text, keyboard = kb)
    }

    suspend fun applyPunishment(
        token: String,
        group: GroupConfigEntity,
        targetId: Long,
        targetName: String,
        action: String,
        muteMinutes: Int,
        reason: String
    ) {
        val mention = userMention(targetId, targetName)
        when (action) {
            "delete" -> {
                repository.log(group.chatId, group.title, "DELETE", "$reason — $targetName", targetId, targetName)
            }
            "warn" -> {
                val count = repository.addWarning(group.chatId, targetId, targetName, reason)
                repository.log(group.chatId, group.title, "WARN", "إنذار ($count/${group.maxWarnings}) — $reason", targetId, targetName)
                if (count >= group.maxWarnings) {
                    repository.clearWarnings(group.chatId, targetId)
                    applyPunishment(token, group, targetId, targetName, group.warnAction, group.warnMuteMinutes, "تجاوز الحد الأقصى للإنذارات")
                } else if (!group.silentMode) {
                    api.sendMessage(token, group.chatId, "تحذير إلى $mention (<b>$count/${group.maxWarnings}</b>)\nالسبب: $reason")
                }
            }
            "mute" -> {
                val until = if (muteMinutes > 0) (System.currentTimeMillis() / 1000L) + muteMinutes * 60L else 0L
                api.restrictChatMember(token, group.chatId, targetId, canSendMessages = false, untilDateSeconds = until)
                repository.setRole(group.chatId, targetId, targetName, "", BotRole.MUTED, if (until > 0) until * 1000L else 0L)
                repository.log(group.chatId, group.title, "MUTE", "كتم $targetName لمدة ${muteMinutes}د — $reason", targetId, targetName)
                if (!group.silentMode) {
                    api.sendMessage(token, group.chatId, "تم كتم $mention لمدة <b>$muteMinutes دقيقة</b>\nالسبب: $reason")
                }
            }
            "kick" -> {
                api.banChatMember(token, group.chatId, targetId, untilDateSeconds = (System.currentTimeMillis() / 1000L) + 45)
                repository.log(group.chatId, group.title, "KICK", "طرد $targetName — $reason", targetId, targetName)
                if (!group.silentMode) {
                    api.sendMessage(token, group.chatId, "تم طرد $mention\nالسبب: $reason")
                }
            }
            "ban" -> {
                api.banChatMember(token, group.chatId, targetId)
                repository.setRole(group.chatId, targetId, targetName, "", BotRole.BANNED)
                repository.log(group.chatId, group.title, "BAN", "حظر $targetName — $reason", targetId, targetName)
                if (!group.silentMode) {
                    api.sendMessage(token, group.chatId, "تم حظر $mention نهائياً\nالسبب: $reason")
                }
            }
        }
    }

    suspend fun resolveEffectiveRole(token: String, chatId: Long, userId: Long, ownerId: Long): BotRole {
        if (ownerId != 0L && userId == ownerId) return BotRole.PRIMARY_OWNER
        val globalDevs = repository.getGlobalDevsOnce()
        if (globalDevs.any { it.userId == userId }) return BotRole.GLOBAL_DEV
        val snap = getAdminSnapshotCached(token, chatId)
        if (snap.creatorId != 0L && userId == snap.creatorId) return BotRole.OWNER
        val dbRole = repository.getRole(chatId, userId)
        if (dbRole.level >= BotRole.OWNER.level) return dbRole
        if (userId in snap.adminIds) return BotRole.ADMIN
        return dbRole
    }

    suspend fun getAdminIdsCached(token: String, chatId: Long, forceRefresh: Boolean = false): Set<Long> {
        return getAdminSnapshotCached(token, chatId, forceRefresh).adminIds
    }

    private suspend fun getAdminSnapshotCached(
        token: String,
        chatId: Long,
        forceRefresh: Boolean = false
    ): GroupAdminSnapshot {
        val now = System.currentTimeMillis()
        val cached = adminCache[chatId]
        if (!forceRefresh && cached != null && now - cached.fetchedAtMs < 60_000L) {
            return cached
        }
        val res = api.getChatAdministrators(token, chatId)
        if (res is ApiResult.Success) {
            val ids = mutableSetOf<Long>()
            var creator = 0L
            for (i in 0 until res.data.length()) {
                val entry = res.data.optJSONObject(i) ?: continue
                val u = entry.optJSONObject("user") ?: continue
                val uid = u.optLong("id")
                val status = entry.optString("status", "")
                if (status == "creator") creator = uid
                ids += uid
            }
            val fresh = GroupAdminSnapshot(now, creator, ids)
            adminCache[chatId] = fresh
            return fresh
        }
        return cached ?: GroupAdminSnapshot(0L, 0L, emptySet())
    }

    fun invalidateAdminCache(chatId: Long) {
        adminCache.remove(chatId)
    }

    fun invalidateForceSubCache(userId: Long) {
        forceSubCache.keys.removeAll { it.endsWith(":$userId") }
    }

    fun invalidateAllForceSubCaches() {
        forceSubCache.clear()
    }

    private fun checkDuplicateViolation(g: GroupConfigEntity, userId: Long, text: String): Boolean {
        val key = "${g.chatId}:$userId"
        val normalized = text.trim().lowercase().take(200)
        if (normalized.isEmpty()) return false
        val prev = duplicateHistory[key]
        val nextCount = if (prev != null && prev.first == normalized) prev.second + 1 else 1
        duplicateHistory[key] = normalized to nextCount
        if (nextCount >= g.duplicateMaxRepeat) {
            duplicateHistory.remove(key)
            return true
        }
        return false
    }

    /**
     * Checks if user is subscribed to the GLOBAL bot activation channel configured in the app.
     * Primary Owner and Global Devs are always allowed.
     */
    suspend fun checkGlobalForceSub(
        token: String,
        userId: Long,
        ownerId: Long,
        bypassCache: Boolean = false
    ): Boolean {
        val prefs = prefsStore.getSnapshot()
        if (!prefs.globalForceSubEnabled || prefs.globalForceSubChannel.isBlank()) return true
        if (ownerId != 0L && userId == ownerId) return true
        if (repository.getGlobalDevsOnce().any { it.userId == userId }) return true

        val parsed = ChannelParser.parse(prefs.globalForceSubChannel, prefs.globalForceSubUrl)
        if (parsed.apiChatId.isBlank()) return true

        val key = "${parsed.apiChatId}:$userId"
        val now = System.currentTimeMillis()
        if (!bypassCache) {
            forceSubCache[key]?.let { (ts, ok) ->
                if (now - ts < 10_000L) return ok
            }
        }
        val res = api.getChatMemberStatus(token, parsed.apiChatId, userId)
        val ok = when (res) {
            is ApiResult.Success -> res.data in listOf("creator", "administrator", "member", "restricted")
            is ApiResult.Error -> {
                val msg = res.message.lowercase()
                // Treat explicit user-not-found as not subscribed; network glitches won't break active chats
                if (msg.contains("user not found") || msg.contains("member not found")) false else true
            }
        }
        forceSubCache[key] = now to ok
        return ok
    }

    suspend fun sendPrivateForceSubGate(token: String, chatId: Long, firstName: String) {
        val prefs = prefsStore.getSnapshot()
        val parsed = ChannelParser.parse(prefs.globalForceSubChannel, prefs.globalForceSubUrl)
        val rows = mutableListOf<List<InlineButton>>()
        if (parsed.buttonUrl.isNotBlank()) {
            rows += listOf(InlineButton("📢 اشترك في قناة البوت أولاً", url = parsed.buttonUrl))
        }
        rows += listOf(InlineButton("✅ تحققت من الاشتراك — عرض المعلومات", callbackData = "pm:check_sub"))
        val text = buildString {
            appendLine("🔒 <b>الاشتراك الإجباري مطلوب</b>")
            appendLine("━━━━━━━━━━━━━━━━")
            appendLine("مرحباً يا <b>${TelegramKeyboardBuilder.escapeHtml(firstName)}</b>،")
            appendLine("لإظهار معلومات بوت <b>درع تلجرام</b> وتشغيله، يجب الاشتراك في القناة الرسمية أولاً:")
            if (parsed.displayLabel.isNotBlank()) {
                appendLine("\n📡 <b>${TelegramKeyboardBuilder.escapeHtml(parsed.displayLabel)}</b>")
            }
            appendLine("")
            append("بعد الاشتراك اضغط زر <b>«✅ تحققت من الاشتراك»</b> وستظهر لك جميع المعلومات فوراً.")
        }
        sendBotPhotoMessage(token, chatId, text, keyboard = rows)
    }

    suspend fun sendGroupForceSubGate(
        token: String,
        chatId: Long,
        groupTitle: String,
        requesterId: Long,
        requesterName: String
    ) {
        val prefs = prefsStore.getSnapshot()
        val parsed = ChannelParser.parse(prefs.globalForceSubChannel, prefs.globalForceSubUrl)
        val rows = mutableListOf<List<InlineButton>>()
        if (parsed.buttonUrl.isNotBlank()) {
            rows += listOf(InlineButton("📢 اشترك في قناة البوت الرسمية", url = parsed.buttonUrl))
        }
        rows += listOf(InlineButton("✅ تأكيد الاشتراك وتفعيل البوت", callbackData = "gsub:$chatId:$requesterId"))
        val text = buildString {
            appendLine("🔒 <b>المجموعة غير مفعّلة بعد!</b>")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("عذراً ${userMention(requesterId, requesterName)}، لتفعيل بوت الحماية في مجموعة <b>${TelegramKeyboardBuilder.escapeHtml(groupTitle)}</b> يجب الاشتراك في قناة البوت أولاً:")
            if (parsed.displayLabel.isNotBlank()) {
                appendLine("📡 <b>${TelegramKeyboardBuilder.escapeHtml(parsed.displayLabel)}</b>")
            }
            appendLine("")
            append("بعد الاشتراك اضغط زر <b>تأكيد الاشتراك وتفعيل البوت</b> وسيعمل فوراً وبشكل معزول لهذه المجموعة.")
        }
        sendBotPhotoMessage(token, chatId, text, keyboard = rows)
    }

    private suspend fun isSubscribedToChannel(token: String, channel: String, userId: Long): Boolean {
        val parsed = ChannelParser.parse(channel)
        if (parsed.apiChatId.isBlank()) return true
        val key = "${parsed.apiChatId}:$userId"
        val now = System.currentTimeMillis()
        forceSubCache[key]?.let { (ts, ok) ->
            if (now - ts < 45_000L) return ok
        }
        val res = api.getChatMemberStatus(token, parsed.apiChatId, userId)
        val ok = if (res is ApiResult.Success) {
            res.data in listOf("creator", "administrator", "member", "restricted")
        } else true
        forceSubCache[key] = now to ok
        return ok
    }

    fun formatTemplate(
        template: String,
        group: GroupConfigEntity,
        userId: Long,
        userName: String,
        username: String
    ): String {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        // Escape stray <, >, & inside user-entered template text so Telegram HTML never crashes
        val safeTemplate = TelegramKeyboardBuilder.escapeHtml(template)
        return safeTemplate
            .replace("{mention}", userMention(userId, userName))
            .replace("{name}", TelegramKeyboardBuilder.escapeHtml(userName))
            .replace("{username}", if (username.isNotBlank()) "@$username" else "بدون معرف")
            .replace("{id}", "<code>$userId</code>")
            .replace("{group}", TelegramKeyboardBuilder.escapeHtml(group.title))
            .replace("{count}", group.memberCount.toString())
            .replace("{date}", dateStr)
    }

    fun userMention(userId: Long, name: String): String =
        "<a href=\"tg://user?id=$userId\">${TelegramKeyboardBuilder.escapeHtml(name)}</a>"
}
