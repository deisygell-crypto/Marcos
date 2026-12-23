package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.data.settings.AiProvider
import com.example.data.settings.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.random.Random

private const val TAG = "OpenSourceAiClient"

class OpenSourceAiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun streamChatCompletion(
        provider: AiProvider,
        settings: UserSettings,
        systemInstruction: String,
        historyPairs: List<Pair<String, String>>, // role ("user"|"assistant") to text
        userPrompt: String,
        attachedImage: Bitmap?,
        onDelta: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val rawBaseUrl = when (provider) {
            AiProvider.CUSTOM -> settings.customBaseUrl.trim()
            else -> provider.defaultBaseUrl
        }.trimEnd('/')

        if (rawBaseUrl.isBlank()) {
            throw IllegalArgumentException("عنوان الخادم (Base URL) فارغ. يرجى ضبطه من قسم التخصيص.")
        }

        val apiKey = settings.apiKeyFor(provider).trim()
        if (provider.requiresKey && apiKey.isBlank()) {
            throw IllegalArgumentException("يتطلب مزوّد ${provider.shortBadge} مفتاح API. أضفه من قسم التخصيص أو اختر (مفتوح مجاني).")
        }

        val modelId = settings.modelIdFor(provider).trim().ifBlank { provider.defaultModel }
        val endpoint = if (rawBaseUrl.endsWith("/chat/completions")) {
            rawBaseUrl
        } else {
            "$rawBaseUrl/chat/completions"
        }

        val messagesArray = JSONArray()
        if (systemInstruction.isNotBlank()) {
            messagesArray.put(
                JSONObject()
                    .put("role", "system")
                    .put("content", systemInstruction)
            )
        }
        historyPairs.forEach { (role, contentText) ->
            messagesArray.put(
                JSONObject()
                    .put("role", role)
                    .put("content", contentText)
            )
        }

        val userMessageObj = JSONObject().put("role", "user")
        if (attachedImage != null && provider != AiProvider.POLLINATIONS && provider != AiProvider.GROQ) {
            val base64Jpeg = encodeBitmapToBase64Jpeg(attachedImage)
            val contentArray = JSONArray()
                .put(JSONObject().put("type", "text").put("text", userPrompt))
                .put(
                    JSONObject()
                        .put("type", "image_url")
                        .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg"))
                )
            userMessageObj.put("content", contentArray)
        } else {
            userMessageObj.put("content", userPrompt)
        }
        messagesArray.put(userMessageObj)

        val requestJson = JSONObject()
            .put("model", modelId)
            .put("messages", messagesArray)
            .put("temperature", settings.temperature.toDouble().coerceIn(0.0, 2.0))
            .put("stream", true)

        val requestBuilder = Request.Builder()
            .url(endpoint)
            .post(requestJson.toString().toRequestBody(jsonMediaType))
            .header("Accept", "text/event-stream, application/json")
            .header("Content-Type", "application/json")

        if (apiKey.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer $apiKey")
        }
        if (provider == AiProvider.OPENROUTER) {
            requestBuilder.header("HTTP-Referer", "https://ofuq-ai.app")
            requestBuilder.header("X-Title", "Ofuq AI")
        }

        client.newCall(requestBuilder.build()).execute().use { response ->
            val body = response.body ?: throw IllegalStateException("رد فارغ من الخادم (${response.code}).")
            if (!response.isSuccessful) {
                val errText = runCatching { body.string() }.getOrDefault("")
                val friendlyErr = extractApiError(errText).ifBlank { "HTTP ${response.code}" }
                Log.e(TAG, "Provider $provider failed: HTTP ${response.code} - $errText")
                throw IllegalStateException("خطأ من ${provider.shortBadge}: $friendlyErr")
            }

            val contentType = response.header("Content-Type").orEmpty().lowercase()
            if (!contentType.contains("event-stream")) {
                val raw = body.string()
                val text = parseNonStreamingCompletion(raw)
                if (text.isNotBlank()) {
                    onDelta(text)
                }
                return@withContext text
            }

            val accumulated = StringBuilder()
            BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    val trimmed = line.trim()
                    if (trimmed.isEmpty() || !trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data == "[DONE]") break

                    val delta = parseStreamChunkDelta(data)
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        onDelta(accumulated.toString())
                    }
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generatePollinationsImage(
        prompt: String,
        aspectOption: ImageAspectOption
    ): Bitmap = withContext(Dispatchers.IO) {
        val (width, height) = when (aspectOption) {
            ImageAspectOption.SQUARE -> 768 to 768
            ImageAspectOption.LANDSCAPE -> 768 to 432
            ImageAspectOption.PORTRAIT -> 432 to 768
            ImageAspectOption.CLASSIC_H -> 768 to 576
            ImageAspectOption.CLASSIC_V -> 576 to 768
        }
        val encodedPrompt = URLEncoder.encode(prompt.trim(), "UTF-8").replace("+", "%20")
        val seed = Random.nextInt(1, 999_999)
        val url = "https://image.pollinations.ai/prompt/$encodedPrompt?width=$width&height=$height&seed=$seed&nologo=true"

        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "image/*")
            .header("User-Agent", "OfuqAI-Android/2.0")
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body ?: throw IllegalStateException("استجابة فارغة من خادم توليد الصور المفتوح.")
            if (!response.isSuccessful) {
                val errBody = runCatching { body.string().take(240) }.getOrDefault("")
                throw IllegalStateException("فشل توليد الصورة عبر Pollinations (HTTP ${response.code}). ${if (response.code == 429) "يرجى الانتظار 45 ثانية بين كل صورة مجانية." else errBody}")
            }
            val bytes = body.bytes()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("تعذر فك ترميز الصورة العائدة من الخادم.")
        }
    }

    private fun parseStreamChunkDelta(jsonText: String): String = runCatching {
        val obj = JSONObject(jsonText)
        val choices = obj.optJSONArray("choices") ?: return ""
        if (choices.length() == 0) return ""
        val first = choices.getJSONObject(0)
        val delta = first.optJSONObject("delta")
        when {
            delta != null && delta.has("content") && !delta.isNull("content") -> delta.optString("content", "")
            delta != null && delta.has("reasoning_content") && !delta.isNull("reasoning_content") -> ""
            first.has("text") && !first.isNull("text") -> first.optString("text", "")
            else -> ""
        }
    }.getOrDefault("")

    private fun parseNonStreamingCompletion(raw: String): String = runCatching {
        val obj = JSONObject(raw)
        val choices = obj.optJSONArray("choices") ?: return raw.trim()
        if (choices.length() == 0) return raw.trim()
        val msg = choices.getJSONObject(0).optJSONObject("message")
        msg?.optString("content", "")?.takeIf { it.isNotBlank() } ?: raw.trim()
    }.getOrDefault(raw.trim())

    private fun extractApiError(raw: String): String = runCatching {
        val obj = JSONObject(raw)
        val err = obj.opt("error")
        when (err) {
            is JSONObject -> err.optString("message", raw.take(220))
            is String -> err
            else -> raw.take(220)
        }
    }.getOrDefault(raw.take(220))

    private fun encodeBitmapToBase64Jpeg(bitmap: Bitmap): String {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }
}
