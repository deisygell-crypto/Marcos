package com.example.guardbot.telegram

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class BotUserInfo(
    val id: Long,
    val firstName: String,
    val username: String,
    val canJoinGroups: Boolean = true,
    val canReadAllGroupMessages: Boolean = true
)

data class InlineButton(
    val text: String,
    val callbackData: String? = null,
    val url: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("text", text)
        if (!callbackData.isNullOrEmpty()) put("callback_data", callbackData)
        if (!url.isNullOrEmpty()) put("url", url)
    }
}

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(
        val message: String,
        val errorCode: Int = 0,
        val retryAfterSeconds: Int = 0
    ) : ApiResult<Nothing>()
}

class TelegramApiClient {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val photoFileIdCache = ConcurrentHashMap<String, String>()

    private val shortClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // HTTP/1.1 avoids stuck HTTP/2 streams on mobile data & VPNs during long-polling
    private val pollingClient = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(38, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun baseUrl(token: String) = "https://api.telegram.org/bot${token.trim()}"

    suspend fun getMe(token: String): ApiResult<BotUserInfo> =
        postJson(token, "getMe", JSONObject()) { json ->
            val r = json.getJSONObject("result")
            BotUserInfo(
                id = r.getLong("id"),
                firstName = r.optString("first_name", "بوت الحماية"),
                username = r.optString("username", ""),
                canJoinGroups = r.optBoolean("can_join_groups", true),
                canReadAllGroupMessages = r.optBoolean("can_read_all_group_messages", false)
            )
        }

    suspend fun getUpdates(
        token: String,
        offset: Long,
        timeoutSeconds: Int = 20
    ): ApiResult<JSONArray> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("offset", offset)
            put("timeout", timeoutSeconds)
            put("limit", 100)
            put(
                "allowed_updates",
                JSONArray(
                    listOf(
                        "message",
                        "edited_message",
                        "channel_post",
                        "edited_channel_post",
                        "callback_query",
                        "chat_member",
                        "my_chat_member",
                        "chat_join_request"
                    )
                )
            )
        }
        val req = Request.Builder()
            .url("${baseUrl(token)}/getUpdates")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
        try {
            pollingClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext ApiResult.Error("استجابة غير صالحة من تلجرام (HTTP ${resp.code})", resp.code)
                if (!json.optBoolean("ok", false)) {
                    val retryAfter = json.optJSONObject("parameters")?.optInt("retry_after", 0) ?: 0
                    return@withContext ApiResult.Error(
                        json.optString("description", "خطأ غير معروف"),
                        json.optInt("error_code", resp.code),
                        retryAfter
                    )
                }
                ApiResult.Success(json.optJSONArray("result") ?: JSONArray())
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "تعذر الاتصال بخوادم تلجرام")
        }
    }

    suspend fun sendMessage(
        token: String,
        chatId: Long,
        text: String,
        parseMode: String = "HTML",
        replyToMessageId: Long? = null,
        keyboard: List<List<InlineButton>>? = null,
        disableWebPagePreview: Boolean = true
    ): ApiResult<JSONObject> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("text", text)
            if (parseMode.isNotEmpty()) put("parse_mode", parseMode)
            put("disable_web_page_preview", disableWebPagePreview)
            if (replyToMessageId != null && replyToMessageId > 0) {
                put("reply_to_message_id", replyToMessageId)
                put("allow_sending_without_reply", true)
            }
            if (!keyboard.isNullOrEmpty()) {
                put("reply_markup", buildInlineKeyboardJson(keyboard))
            }
        }
        return postJson(token, "sendMessage", payload) { it.getJSONObject("result") }
    }

    suspend fun editMessageText(
        token: String,
        chatId: Long,
        messageId: Long,
        text: String,
        parseMode: String = "HTML",
        keyboard: List<List<InlineButton>>? = null
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("message_id", messageId)
            put("text", text)
            if (parseMode.isNotEmpty()) put("parse_mode", parseMode)
            put("disable_web_page_preview", true)
            if (keyboard != null) {
                put("reply_markup", buildInlineKeyboardJson(keyboard))
            }
        }
        return postJson(token, "editMessageText", payload) { true }
    }

    suspend fun editMessageCaption(
        token: String,
        chatId: Long,
        messageId: Long,
        caption: String,
        parseMode: String = "HTML",
        keyboard: List<List<InlineButton>>? = null
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("message_id", messageId)
            put("caption", caption.take(1024))
            if (parseMode.isNotEmpty()) put("parse_mode", parseMode)
            if (keyboard != null) {
                put("reply_markup", buildInlineKeyboardJson(keyboard))
            }
        }
        return postJson(token, "editMessageCaption", payload) { true }
    }

    suspend fun sendPhotoWithCache(
        token: String,
        chatId: Long,
        photoFile: File,
        caption: String,
        parseMode: String = "HTML",
        replyToMessageId: Long? = null,
        keyboard: List<List<InlineButton>>? = null
    ): ApiResult<JSONObject> {
        val cacheKey = "${token.hashCode()}:${photoFile.absolutePath}:${photoFile.lastModified()}:${photoFile.length()}"
        val cachedFileId = photoFileIdCache[cacheKey]
        if (!cachedFileId.isNullOrBlank()) {
            val payload = JSONObject().apply {
                put("chat_id", chatId)
                put("photo", cachedFileId)
                put("caption", caption.take(1024))
                if (parseMode.isNotEmpty()) put("parse_mode", parseMode)
                if (replyToMessageId != null && replyToMessageId > 0) {
                    put("reply_to_message_id", replyToMessageId)
                    put("allow_sending_without_reply", true)
                }
                if (!keyboard.isNullOrEmpty()) {
                    put("reply_markup", buildInlineKeyboardJson(keyboard))
                }
            }
            val fastRes = postJson(token, "sendPhoto", payload) { it.getJSONObject("result") }
            if (fastRes is ApiResult.Success) return fastRes
            // File ID may have expired or belonged to a different token — clear and upload fresh
            photoFileIdCache.remove(cacheKey)
        }
        val uploadRes = sendPhotoFile(token, chatId, photoFile, caption, parseMode, replyToMessageId, keyboard)
        if (uploadRes is ApiResult.Success) {
            val photos = uploadRes.data.optJSONArray("photo")
            val bestId = if (photos != null && photos.length() > 0) {
                photos.optJSONObject(photos.length() - 1)?.optString("file_id").orEmpty()
            } else ""
            if (bestId.isNotBlank()) {
                photoFileIdCache[cacheKey] = bestId
            }
        }
        return uploadRes
    }

    suspend fun sendPhotoFile(
        token: String,
        chatId: Long,
        photoFile: File,
        caption: String,
        parseMode: String = "HTML",
        replyToMessageId: Long? = null,
        keyboard: List<List<InlineButton>>? = null
    ): ApiResult<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val builder = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("chat_id", chatId.toString())
                .addFormDataPart(
                    "photo",
                    photoFile.name,
                    photoFile.asRequestBody("image/jpeg".toMediaType())
                )
                .addFormDataPart("caption", caption.take(1024))
            if (parseMode.isNotEmpty()) builder.addFormDataPart("parse_mode", parseMode)
            if (replyToMessageId != null && replyToMessageId > 0) {
                builder.addFormDataPart("reply_to_message_id", replyToMessageId.toString())
                builder.addFormDataPart("allow_sending_without_reply", "true")
            }
            if (!keyboard.isNullOrEmpty()) {
                builder.addFormDataPart("reply_markup", buildInlineKeyboardJson(keyboard).toString())
            }
            val req = Request.Builder()
                .url("${baseUrl(token)}/sendPhoto")
                .post(builder.build())
                .build()
            shortClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext ApiResult.Error("استجابة غير صالحة (HTTP ${resp.code})", resp.code)
                if (!json.optBoolean("ok", false)) {
                    return@withContext ApiResult.Error(
                        json.optString("description", "فشل إرسال الصورة"),
                        json.optInt("error_code", resp.code)
                    )
                }
                ApiResult.Success(json.getJSONObject("result"))
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "خطأ في رفع الصورة")
        }
    }

    suspend fun deleteMessage(token: String, chatId: Long, messageId: Long): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("message_id", messageId)
        }
        return postJson(token, "deleteMessage", payload) { true }
    }

    suspend fun answerCallbackQuery(
        token: String,
        callbackQueryId: String,
        text: String? = null,
        showAlert: Boolean = false
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("callback_query_id", callbackQueryId)
            if (!text.isNullOrEmpty()) put("text", text.take(200))
            put("show_alert", showAlert)
        }
        return postJson(token, "answerCallbackQuery", payload) { true }
    }

    suspend fun banChatMember(
        token: String,
        chatId: Long,
        userId: Long,
        untilDateSeconds: Long = 0L,
        revokeMessages: Boolean = false
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("user_id", userId)
            if (untilDateSeconds > 0) put("until_date", untilDateSeconds)
            if (revokeMessages) put("revoke_messages", true)
        }
        return postJson(token, "banChatMember", payload) { true }
    }

    suspend fun unbanChatMember(
        token: String,
        chatId: Long,
        userId: Long
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("user_id", userId)
            put("only_if_banned", true)
        }
        return postJson(token, "unbanChatMember", payload) { true }
    }

    suspend fun restrictChatMember(
        token: String,
        chatId: Long,
        userId: Long,
        canSendMessages: Boolean,
        untilDateSeconds: Long = 0L
    ): ApiResult<Boolean> {
        val permissions = JSONObject().apply {
            put("can_send_messages", canSendMessages)
            put("can_send_audios", canSendMessages)
            put("can_send_documents", canSendMessages)
            put("can_send_photos", canSendMessages)
            put("can_send_videos", canSendMessages)
            put("can_send_video_notes", canSendMessages)
            put("can_send_voice_notes", canSendMessages)
            put("can_send_polls", canSendMessages)
            put("can_send_other_messages", canSendMessages)
            put("can_add_web_page_previews", canSendMessages)
            put("can_invite_users", true)
        }
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("user_id", userId)
            put("permissions", permissions)
            if (untilDateSeconds > 0) put("until_date", untilDateSeconds)
        }
        return postJson(token, "restrictChatMember", payload) { true }
    }

    suspend fun setChatAllPermissions(
        token: String,
        chatId: Long,
        canSend: Boolean
    ): ApiResult<Boolean> {
        val permissions = JSONObject().apply {
            put("can_send_messages", canSend)
            put("can_send_audios", canSend)
            put("can_send_documents", canSend)
            put("can_send_photos", canSend)
            put("can_send_videos", canSend)
            put("can_send_video_notes", canSend)
            put("can_send_voice_notes", canSend)
            put("can_send_polls", canSend)
            put("can_send_other_messages", canSend)
            put("can_add_web_page_previews", canSend)
            put("can_invite_users", true)
        }
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("permissions", permissions)
        }
        return postJson(token, "setChatPermissions", payload) { true }
    }

    suspend fun promoteChatMember(
        token: String,
        chatId: Long,
        userId: Long,
        promote: Boolean
    ): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("user_id", userId)
            put("can_manage_chat", promote)
            put("can_delete_messages", promote)
            put("can_restrict_members", promote)
            put("can_invite_users", promote)
            put("can_pin_messages", promote)
            put("can_manage_topics", false)
            put("can_promote_members", false)
        }
        return postJson(token, "promoteChatMember", payload) { true }
    }

    suspend fun pinChatMessage(token: String, chatId: Long, messageId: Long, silent: Boolean = false): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("message_id", messageId)
            put("disable_notification", silent)
        }
        return postJson(token, "pinChatMessage", payload) { true }
    }

    suspend fun unpinChatMessage(token: String, chatId: Long, messageId: Long? = null): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            if (messageId != null && messageId > 0) put("message_id", messageId)
        }
        return postJson(token, "unpinChatMessage", payload) { true }
    }

    suspend fun getChatMemberStatus(token: String, chatId: String, userId: Long): ApiResult<String> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("user_id", userId)
        }
        return postJson(token, "getChatMember", payload) { json ->
            json.getJSONObject("result").optString("status", "left")
        }
    }

    suspend fun getChatMemberCount(token: String, chatId: Long): ApiResult<Int> {
        val payload = JSONObject().apply { put("chat_id", chatId) }
        return postJson(token, "getChatMemberCount", payload) { it.optInt("result", 0) }
    }

    suspend fun getChatAdministrators(token: String, chatId: Long): ApiResult<JSONArray> {
        val payload = JSONObject().apply { put("chat_id", chatId) }
        return postJson(token, "getChatAdministrators", payload) { it.optJSONArray("result") ?: JSONArray() }
    }

    suspend fun getChat(token: String, chatId: String): ApiResult<JSONObject> {
        val payload = JSONObject().apply { put("chat_id", chatId) }
        return postJson(token, "getChat", payload) { it.getJSONObject("result") }
    }

    suspend fun leaveChat(token: String, chatId: Long): ApiResult<Boolean> {
        val payload = JSONObject().apply { put("chat_id", chatId) }
        return postJson(token, "leaveChat", payload) { true }
    }

    suspend fun copyMessage(
        token: String,
        toChatId: Long,
        fromChatId: Long,
        messageId: Long,
        caption: String? = null,
        keyboard: List<List<InlineButton>>? = null
    ): ApiResult<JSONObject> {
        val payload = JSONObject().apply {
            put("chat_id", toChatId)
            put("from_chat_id", fromChatId)
            put("message_id", messageId)
            if (caption != null) {
                put("caption", caption.take(1024))
                put("parse_mode", "HTML")
            }
            if (!keyboard.isNullOrEmpty()) {
                put("reply_markup", buildInlineKeyboardJson(keyboard))
            }
        }
        return postJson(token, "copyMessage", payload) { it.getJSONObject("result") }
    }

    suspend fun approveChatJoinRequest(token: String, chatId: Long, userId: Long): ApiResult<Boolean> {
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put("user_id", userId)
        }
        return postJson(token, "approveChatJoinRequest", payload) { true }
    }

    suspend fun sendMediaByFileId(
        token: String,
        chatId: Long,
        fileType: String,
        fileId: String,
        caption: String = "",
        keyboard: List<List<InlineButton>>? = null
    ): ApiResult<JSONObject> {
        val (method, field) = when (fileType) {
            "photo" -> "sendPhoto" to "photo"
            "video" -> "sendVideo" to "video"
            "audio" -> "sendAudio" to "audio"
            "voice" -> "sendVoice" to "voice"
            else -> "sendDocument" to "document"
        }
        val payload = JSONObject().apply {
            put("chat_id", chatId)
            put(field, fileId)
            if (caption.isNotBlank()) {
                put("caption", caption.take(1024))
                put("parse_mode", "HTML")
            }
            if (!keyboard.isNullOrEmpty()) {
                put("reply_markup", buildInlineKeyboardJson(keyboard))
            }
        }
        return postJson(token, method, payload) { it.getJSONObject("result") }
    }

    suspend fun deleteWebhook(token: String): ApiResult<Boolean> {
        val payload = JSONObject().apply { put("drop_pending_updates", false) }
        return postJson(token, "deleteWebhook", payload) { true }
    }

    suspend fun setMyCommands(token: String, commands: List<Pair<String, String>>): ApiResult<Boolean> {
        val arr = JSONArray()
        commands.forEach { (cmd, desc) ->
            arr.put(JSONObject().apply {
                put("command", cmd)
                put("description", desc)
            })
        }
        val payload = JSONObject().apply { put("commands", arr) }
        return postJson(token, "setMyCommands", payload) { true }
    }

    private fun buildInlineKeyboardJson(rows: List<List<InlineButton>>): JSONObject {
        val matrix = JSONArray()
        rows.forEach { row ->
            val rowArr = JSONArray()
            row.forEach { btn -> rowArr.put(btn.toJson()) }
            matrix.put(rowArr)
        }
        return JSONObject().put("inline_keyboard", matrix)
    }

    private suspend fun <T> postJson(
        token: String,
        method: String,
        payload: JSONObject,
        parser: (JSONObject) -> T
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${baseUrl(token)}/$method")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        try {
            shortClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                    ?: return@withContext ApiResult.Error("استجابة غير صالحة من تلجرام (HTTP ${resp.code})", resp.code)
                if (!json.optBoolean("ok", false)) {
                    val retryAfter = json.optJSONObject("parameters")?.optInt("retry_after", 0) ?: 0
                    return@withContext ApiResult.Error(
                        json.optString("description", "خطأ في API تلجرام"),
                        json.optInt("error_code", resp.code),
                        retryAfter
                    )
                }
                ApiResult.Success(parser(json))
            }
        } catch (e: Exception) {
            ApiResult.Error(e.message ?: "خطأ في الاتصال بالإنترنت")
        }
    }
}
