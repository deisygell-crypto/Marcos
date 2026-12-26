package com.example.guardbot.factory.engines

import android.content.Context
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
 * Shared multi-tenant runtime context passed into every spawned child bot engine.
 * Guarantees isolated force-sub caching, file_id photo caching, owner verification,
 * and clean HTML formatting across all 10 bot types.
 */
class ChildBotContext(
    val context: Context,
    val api: TelegramApiClient,
    val repo: FactoryRepository,
    val primaryOwnerId: Long
) {
    // Key: "$botId:$channel:$userId" -> (ts, ok)
    private val forceSubCache = ConcurrentHashMap<String, Pair<Long, Boolean>>()

    // Per-bot conversational pending states: "$botId:$userId" -> state string
    val pendingStates = ConcurrentHashMap<String, String>()

    fun isOwner(bot: FactoryBotEntity, userId: Long): Boolean =
        userId == bot.ownerUserId || (primaryOwnerId != 0L && userId == primaryOwnerId)

    fun esc(raw: String): String = TelegramKeyboardBuilder.escapeHtml(raw)

    fun mention(userId: Long, name: String): String =
        "<a href=\"tg://user?id=$userId\">${esc(name)}</a>"

    fun formatWelcome(bot: FactoryBotEntity, userId: Long, firstName: String, username: String): String {
        val safe = esc(bot.welcomeText)
        return safe
            .replace("{mention}", mention(userId, firstName))
            .replace("{name}", esc(firstName))
            .replace("{username}", if (username.isNotBlank()) "@$username" else "بدون معرف")
            .replace("{id}", "<code>$userId</code>")
            .replace("{bot}", esc(bot.firstName))
    }

    fun invalidateForceSub(botId: Long, userId: Long) {
        forceSubCache.keys.removeAll { it.startsWith("$botId:") && it.endsWith(":$userId") }
    }

    suspend fun checkForceSub(bot: FactoryBotEntity, userId: Long, bypassCache: Boolean = false): Boolean {
        if (!bot.forceSubEnabled || bot.forceSubChannel.isBlank()) return true
        if (isOwner(bot, userId)) return true
        val parsed = ChannelParser.parse(bot.forceSubChannel, bot.forceSubUrl)
        if (parsed.apiChatId.isBlank()) return true
        val key = "${bot.botId}:${parsed.apiChatId}:$userId"
        val now = System.currentTimeMillis()
        if (!bypassCache) {
            forceSubCache[key]?.let { (ts, ok) ->
                if (now - ts < 10_000L) return ok
            }
        }
        val res = api.getChatMemberStatus(bot.token, parsed.apiChatId, userId)
        val ok = when (res) {
            is ApiResult.Success -> res.data in listOf("creator", "administrator", "member", "restricted")
            is ApiResult.Error -> {
                val m = res.message.lowercase()
                !(m.contains("user not found") || m.contains("member not found"))
            }
        }
        forceSubCache[key] = now to ok
        return ok
    }

    suspend fun sendPhotoOrText(
        bot: FactoryBotEntity,
        chatId: Long,
        caption: String,
        keyboard: List<List<InlineButton>>? = null,
        replyToMessageId: Long? = null
    ): ApiResult<JSONObject> {
        val file = WelcomeAssetHelper.getDefaultBannerFile(context)
        if (file != null && file.exists()) {
            val res = api.sendPhotoWithCache(
                token = bot.token,
                chatId = chatId,
                photoFile = file,
                caption = caption,
                replyToMessageId = replyToMessageId,
                keyboard = keyboard
            )
            if (res is ApiResult.Success) return res
        }
        return api.sendMessage(
            token = bot.token,
            chatId = chatId,
            text = caption,
            replyToMessageId = replyToMessageId,
            keyboard = keyboard
        )
    }

    suspend fun sendForceSubGate(bot: FactoryBotEntity, chatId: Long, firstName: String) {
        val parsed = ChannelParser.parse(bot.forceSubChannel, bot.forceSubUrl)
        val rows = mutableListOf<List<InlineButton>>()
        if (parsed.buttonUrl.isNotBlank()) {
            rows += listOf(InlineButton("📢 اشترك في القناة أولاً", url = parsed.buttonUrl))
        }
        rows += listOf(InlineButton("✅ تحققت من الاشتراك", callbackData = "fs:check"))
        val text = buildString {
            appendLine("🔒 <b>الاشتراك الإجباري مطلوب</b>")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("أهلاً <b>${esc(firstName)}</b>، لتشغيل بوت <b>${esc(bot.firstName)}</b> اشترك في القناة التالية أولاً:")
            if (parsed.displayLabel.isNotBlank()) {
                appendLine("\n📡 <b>${esc(parsed.displayLabel)}</b>")
            }
            append("\nبعد الاشتراك اضغط زر <b>«✅ تحققت من الاشتراك»</b>.")
        }
        sendPhotoOrText(bot, chatId, text, rows)
    }

    suspend fun editSmart(
        bot: FactoryBotEntity,
        chatId: Long,
        messageId: Long,
        isPhoto: Boolean,
        text: String,
        keyboard: List<List<InlineButton>>? = null
    ) {
        val res = if (isPhoto) {
            api.editMessageCaption(bot.token, chatId, messageId, text.take(1024), keyboard = keyboard)
        } else {
            api.editMessageText(bot.token, chatId, messageId, text, keyboard = keyboard)
        }
        if (res is ApiResult.Error && !res.message.lowercase().contains("not modified")) {
            if (isPhoto) api.editMessageText(bot.token, chatId, messageId, text, keyboard = keyboard)
            else api.editMessageCaption(bot.token, chatId, messageId, text.take(1024), keyboard = keyboard)
        }
    }

    suspend fun broadcastToAll(bot: FactoryBotEntity, messageText: String): Pair<Int, Int> {
        val subs = repo.getSubscribers(bot.botId).filter { !it.isBlocked }
        var sent = 0
        subs.forEach { s ->
            val r = api.sendMessage(
                bot.token,
                s.userId,
                "📢 <b>رسالة عامة من ${esc(bot.firstName)}</b>\n━━━━━━━━━━━━━━━━\n${esc(messageText)}"
            )
            if (r is ApiResult.Success) sent++
        }
        return sent to subs.size
    }

    fun extractMedia(msg: JSONObject): Pair<String, String>? {
        msg.optJSONArray("photo")?.let { arr ->
            if (arr.length() > 0) {
                val id = arr.optJSONObject(arr.length() - 1)?.optString("file_id").orEmpty()
                if (id.isNotBlank()) return "photo" to id
            }
        }
        msg.optJSONObject("document")?.optString("file_id")?.takeIf { it.isNotBlank() }?.let { return "document" to it }
        msg.optJSONObject("video")?.optString("file_id")?.takeIf { it.isNotBlank() }?.let { return "video" to it }
        msg.optJSONObject("audio")?.optString("file_id")?.takeIf { it.isNotBlank() }?.let { return "audio" to it }
        msg.optJSONObject("voice")?.optString("file_id")?.takeIf { it.isNotBlank() }?.let { return "voice" to it }
        return null
    }
}
