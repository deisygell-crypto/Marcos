package com.example.moodvoice.data

import com.example.moodvoice.model.SynthesizedAudio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class TelegramBotInfo(
    val id: Long,
    val username: String,
    val firstName: String
)

data class InlineButton(
    val text: String,
    val callbackData: String
)

sealed class TelegramIncoming {
    data class TextMessage(
        val updateId: Long,
        val chatId: Long,
        val messageId: Long,
        val userName: String,
        val text: String
    ) : TelegramIncoming()

    data class CallbackTap(
        val updateId: Long,
        val callbackId: String,
        val chatId: Long,
        val messageId: Long,
        val userName: String,
        val data: String
    ) : TelegramIncoming()

    data class AudioSample(
        val updateId: Long,
        val chatId: Long,
        val messageId: Long,
        val userName: String,
        val fileId: String,
        val durationSec: Int,
        val fileName: String,
        val mimeType: String,
        val caption: String
    ) : TelegramIncoming()

    data class Ignored(val updateId: Long) : TelegramIncoming()
}

class TelegramApiClient(private val httpClient: OkHttpClient) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun baseUrl(token: String) = "https://api.telegram.org/bot$token"

    suspend fun getMe(token: String): Result<TelegramBotInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("${baseUrl(token)}/getMe").get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                    error(json.optString("description").ifBlank { "توكن البوت غير صالح (HTTP ${resp.code})" })
                }
                val r = json.getJSONObject("result")
                TelegramBotInfo(
                    id = r.optLong("id"),
                    username = r.optString("username"),
                    firstName = r.optString("first_name")
                )
            }
        }
    }

    suspend fun getUpdates(token: String, offset: Long, timeoutSec: Int = 25): Result<List<TelegramIncoming>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "${baseUrl(token)}/getUpdates?offset=$offset&timeout=$timeoutSec&allowed_updates=%5B%22message%22%2C%22callback_query%22%5D"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                        error(json.optString("description").ifBlank { "HTTP ${resp.code}" })
                    }
                    val arr = json.optJSONArray("result") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val u = arr.getJSONObject(i)
                            val updateId = u.optLong("update_id")
                            when {
                                u.has("callback_query") -> {
                                    val cq = u.getJSONObject("callback_query")
                                    val msg = cq.optJSONObject("message")
                                    val chat = msg?.optJSONObject("chat")
                                    val from = cq.optJSONObject("from")
                                    if (chat != null && msg != null) {
                                        add(
                                            TelegramIncoming.CallbackTap(
                                                updateId = updateId,
                                                callbackId = cq.optString("id"),
                                                chatId = chat.optLong("id"),
                                                messageId = msg.optLong("message_id"),
                                                userName = from?.optString("first_name").orEmpty().ifBlank { "مستخدم" },
                                                data = cq.optString("data")
                                            )
                                        )
                                    } else add(TelegramIncoming.Ignored(updateId))
                                }

                                u.has("message") -> {
                                    val m = u.getJSONObject("message")
                                    val chat = m.optJSONObject("chat")
                                    val from = m.optJSONObject("from")
                                    val isBot = from?.optBoolean("is_bot", false) ?: false
                                    val senderName = from?.optString("first_name").orEmpty().ifBlank { "عضو" }
                                    val text = m.optString("text")
                                    when {
                                        chat == null || isBot -> add(TelegramIncoming.Ignored(updateId))
                                        m.has("voice") -> {
                                            val v = m.getJSONObject("voice")
                                            add(
                                                TelegramIncoming.AudioSample(
                                                    updateId = updateId,
                                                    chatId = chat.optLong("id"),
                                                    messageId = m.optLong("message_id"),
                                                    userName = senderName,
                                                    fileId = v.optString("file_id"),
                                                    durationSec = v.optInt("duration", 0),
                                                    fileName = "voice_${m.optLong("message_id")}.ogg",
                                                    mimeType = v.optString("mime_type").ifBlank { "audio/ogg" },
                                                    caption = m.optString("caption").trim()
                                                )
                                            )
                                        }
                                        m.has("audio") -> {
                                            val a = m.getJSONObject("audio")
                                            add(
                                                TelegramIncoming.AudioSample(
                                                    updateId = updateId,
                                                    chatId = chat.optLong("id"),
                                                    messageId = m.optLong("message_id"),
                                                    userName = senderName,
                                                    fileId = a.optString("file_id"),
                                                    durationSec = a.optInt("duration", 0),
                                                    fileName = a.optString("file_name").ifBlank { "audio_${m.optLong("message_id")}.mp3" },
                                                    mimeType = a.optString("mime_type").ifBlank { "audio/mpeg" },
                                                    caption = m.optString("caption").trim()
                                                )
                                            )
                                        }
                                        text.isNotBlank() -> {
                                            add(
                                                TelegramIncoming.TextMessage(
                                                    updateId = updateId,
                                                    chatId = chat.optLong("id"),
                                                    messageId = m.optLong("message_id"),
                                                    userName = senderName,
                                                    text = text
                                                )
                                            )
                                        }
                                        else -> add(TelegramIncoming.Ignored(updateId))
                                    }
                                }

                                else -> add(TelegramIncoming.Ignored(updateId))
                            }
                        }
                    }
                }
            }
        }

    suspend fun sendMessage(
        token: String,
        chatId: Long,
        text: String,
        keyboard: List<List<InlineButton>>? = null,
        replyToMessageId: Long? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("chat_id", chatId)
                put("text", text)
                if (replyToMessageId != null) put("reply_to_message_id", replyToMessageId)
                if (!keyboard.isNullOrEmpty()) {
                    put("reply_markup", buildInlineMarkup(keyboard))
                }
            }
            postJson("${baseUrl(token)}/sendMessage", payload)
        }
    }

    suspend fun editMessageText(
        token: String,
        chatId: Long,
        messageId: Long,
        text: String,
        keyboard: List<List<InlineButton>>? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("chat_id", chatId)
                put("message_id", messageId)
                put("text", text)
                if (!keyboard.isNullOrEmpty()) {
                    put("reply_markup", buildInlineMarkup(keyboard))
                }
            }
            postJson("${baseUrl(token)}/editMessageText", payload)
        }
    }

    suspend fun answerCallbackQuery(token: String, callbackId: String, toast: String = ""): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("callback_query_id", callbackId)
                    if (toast.isNotBlank()) put("text", toast)
                }
                postJson("${baseUrl(token)}/answerCallbackQuery", payload)
            }
        }

    suspend fun sendChatAction(token: String, chatId: Long, action: String = "record_voice"): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("chat_id", chatId)
                    put("action", action)
                }
                postJson("${baseUrl(token)}/sendChatAction", payload)
            }
        }

    suspend fun downloadFile(token: String, fileId: String): Result<Pair<ByteArray, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val infoReq = Request.Builder()
                    .url("${baseUrl(token)}/getFile?file_id=$fileId")
                    .get()
                    .build()
                val filePath = httpClient.newCall(infoReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    if (!resp.isSuccessful || !json.optBoolean("ok", false)) {
                        error(json.optString("description").ifBlank { "فشل جلب رابط الملف من تليجرام" })
                    }
                    json.getJSONObject("result").optString("file_path")
                        .takeIf { it.isNotBlank() } ?: error("مسار الملف فارغ")
                }

                val dlReq = Request.Builder()
                    .url("https://api.telegram.org/file/bot$token/$filePath")
                    .get()
                    .build()
                httpClient.newCall(dlReq).execute().use { resp ->
                    if (!resp.isSuccessful) error("فشل تحميل البصمة الصوتية (HTTP ${resp.code})")
                    val bytes = resp.body?.bytes() ?: error("الملف الصوتي فارغ")
                    if (bytes.size > 20 * 1024 * 1024) error("الملف أكبر من 20MB — أرسل عيّنة أقصر (10 إلى 60 ثانية)")
                    val ext = filePath.substringAfterLast('.', "ogg").lowercase()
                    bytes to ext
                }
            }
        }

    suspend fun sendVoiceNote(
        token: String,
        chatId: Long,
        audio: SynthesizedAudio,
        caption: String,
        replyToMessageId: Long? = null,
        keyboard: List<List<InlineButton>>? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val ext = audio.extension.lowercase()
        val canTryVoice = ext == "ogg" || ext == "mp3" || ext == "m4a"
        if (canTryVoice) {
            val voiceRes = uploadAudio(token, "sendVoice", "voice", chatId, audio, caption, replyToMessageId, keyboard)
            if (voiceRes.isSuccess) return@withContext voiceRes
        }
        uploadAudio(token, "sendAudio", "audio", chatId, audio, caption, replyToMessageId, keyboard)
    }

    private fun uploadAudio(
        token: String,
        endpoint: String,
        fieldName: String,
        chatId: Long,
        audio: SynthesizedAudio,
        caption: String,
        replyToMessageId: Long?,
        keyboard: List<List<InlineButton>>?
    ): Result<Unit> = runCatching {
        val filename = "mood_voice_${System.currentTimeMillis()}.${audio.extension}"
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("chat_id", chatId.toString())
            .addFormDataPart("caption", caption)
            .addFormDataPart(
                fieldName,
                filename,
                audio.bytes.toRequestBody(audio.mimeType.toMediaType())
            )
            .apply {
                if (replyToMessageId != null) addFormDataPart("reply_to_message_id", replyToMessageId.toString())
                if (!keyboard.isNullOrEmpty()) addFormDataPart("reply_markup", buildInlineMarkup(keyboard).toString())
            }
            .build()

        val req = Request.Builder()
            .url("${baseUrl(token)}/$endpoint")
            .post(body)
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(respBody) }.getOrNull()
            if (!resp.isSuccessful || json?.optBoolean("ok", false) != true) {
                error(json?.optString("description")?.takeIf { it.isNotBlank() } ?: "HTTP ${resp.code}")
            }
        }
    }

    private fun buildInlineMarkup(rows: List<List<InlineButton>>): JSONObject {
        val inlineKeyboard = JSONArray()
        rows.forEach { row ->
            val jRow = JSONArray()
            row.forEach { btn ->
                jRow.put(
                    JSONObject().apply {
                        put("text", btn.text)
                        put("callback_data", btn.callbackData)
                    }
                )
            }
            inlineKeyboard.put(jRow)
        }
        return JSONObject().put("inline_keyboard", inlineKeyboard)
    }

    private fun postJson(url: String, payload: JSONObject) {
        val req = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (!resp.isSuccessful || json?.optBoolean("ok", false) != true) {
                error(json?.optString("description")?.takeIf { it.isNotBlank() } ?: "HTTP ${resp.code}")
            }
        }
    }
}
