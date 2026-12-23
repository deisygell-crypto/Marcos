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

val DEFAULT_POLLINATIONS_TEXT_MODELS = listOf(
    "openai",
    "mistral",
    "deepseek",
    "llama",
    "qwen",
    "openai/gpt-5.4-nano",
    "deepseek/deepseek-v4.1-flash",
    "mistralai/mistral-small-4",
    "z-ai/glm-5.3-flash"
)

val DEFAULT_POLLINATIONS_IMAGE_MODELS = listOf(
    "flux",
    "zimage",
    "sana"
)

data class ImageGenerationResult(
    val bitmap: Bitmap,
    val modelUsed: String,
    val seed: Int
)

class OpenSourceAiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var cachedTextModels: List<String>? = null

    @Volatile
    private var cachedImageModels: List<String>? = null

    suspend fun fetchLivePollinationsTextModels(forceRefresh: Boolean = false): List<String> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh && !cachedTextModels.isNullOrEmpty()) {
                return@withContext cachedTextModels!!
            }
            try {
                val request = Request.Builder()
                    .url("https://text.pollinations.ai/models")
                    .get()
                    .header("Accept", "application/json")
                    .header("User-Agent", "OfuqAI-Android/3.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext DEFAULT_POLLINATIONS_TEXT_MODELS
                    val bodyStr = response.body?.string().orEmpty()
                    val parsed = parseModelList(bodyStr)
                    if (parsed.isNotEmpty()) {
                        val merged = (parsed + DEFAULT_POLLINATIONS_TEXT_MODELS).distinct().take(24)
                        cachedTextModels = merged
                        return@withContext merged
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Live text model discovery failed, using verified defaults", e)
            }
            DEFAULT_POLLINATIONS_TEXT_MODELS
        }

    suspend fun fetchLivePollinationsImageModels(forceRefresh: Boolean = false): List<String> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh && !cachedImageModels.isNullOrEmpty()) {
                return@withContext cachedImageModels!!
            }
            try {
                val request = Request.Builder()
                    .url("https://image.pollinations.ai/models")
                    .get()
                    .header("Accept", "application/json")
                    .header("User-Agent", "OfuqAI-Android/3.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext DEFAULT_POLLINATIONS_IMAGE_MODELS
                    val bodyStr = response.body?.string().orEmpty()
                    val parsed = parseModelList(bodyStr)
                    if (parsed.isNotEmpty()) {
                        val merged = (parsed + DEFAULT_POLLINATIONS_IMAGE_MODELS).distinct().take(12)
                        cachedImageModels = merged
                        return@withContext merged
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Live image model discovery failed, using verified defaults", e)
            }
            DEFAULT_POLLINATIONS_IMAGE_MODELS
        }

    private fun parseModelList(rawJson: String): List<String> = runCatching {
        val trimmed = rawJson.trim()
        val results = mutableListOf<String>()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                val item = arr.get(i)
                when (item) {
                    is String -> if (item.isNotBlank()) results.add(item.trim())
                    is JSONObject -> {
                        val name = item.optString("name").ifBlank { item.optString("id") }
                        if (name.isNotBlank()) results.add(name.trim())
                    }
                }
            }
        }
        results.distinct()
    }.getOrDefault(emptyList())

    suspend fun streamChatCompletion(
        provider: AiProvider,
        settings: UserSettings,
        systemInstruction: String,
        historyPairs: List<Pair<String, String>>,
        userPrompt: String,
        attachedImage: Bitmap?,
        onModelUsed: (String) -> Unit = {},
        onDelta: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val primaryModel = settings.modelIdFor(provider).trim().ifBlank { provider.defaultModel }

        // Smart automatic multi-model failover chain for keyless Pollinations!
        val candidateModels = if (provider == AiProvider.POLLINATIONS) {
            (listOf(primaryModel, "openai", "mistral", "deepseek", "llama")).distinct()
        } else {
            listOf(primaryModel)
        }

        var lastError: Exception? = null
        for ((index, modelId) in candidateModels.withIndex()) {
            currentCoroutineContext().ensureActive()
            try {
                onModelUsed(modelId)
                val result = executeSingleChatStream(
                    provider = provider,
                    settings = settings,
                    modelId = modelId,
                    systemInstruction = systemInstruction,
                    historyPairs = historyPairs,
                    userPrompt = userPrompt,
                    attachedImage = attachedImage,
                    onDelta = onDelta
                )
                if (result.isNotBlank()) {
                    return@withContext result
                }
                lastError = IllegalStateException("رد فارغ من النموذج ($modelId)")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                val isLast = index == candidateModels.lastIndex
                if (isLast || !shouldRetryNextModel(e, provider)) {
                    throw e
                }
                Log.w(TAG, "Model $modelId failed on $provider; auto-switching to next free model", e)
            }
        }
        throw lastError ?: IllegalStateException("تعذر الحصول على رد من النماذج المتاحة.")
    }

    private fun shouldRetryNextModel(e: Exception, provider: AiProvider): Boolean {
        if (provider != AiProvider.POLLINATIONS) return false
        val msg = e.message.orEmpty().lowercase()
        // Never swallow key errors or bad URL config — only transient/model errors
        return "429" in msg || "500" in msg || "502" in msg || "503" in msg || "504" in msg ||
            "404" in msg || "400" in msg || "timeout" in msg || "reset" in msg ||
            "not found" in msg || "overload" in msg || "unavailable" in msg ||
            "رد فارغ" in msg || e is java.io.IOException
    }

    private suspend fun executeSingleChatStream(
        provider: AiProvider,
        settings: UserSettings,
        modelId: String,
        systemInstruction: String,
        historyPairs: List<Pair<String, String>>,
        userPrompt: String,
        attachedImage: Bitmap?,
        onDelta: (String) -> Unit
    ): String {
        val rawBaseUrl = when (provider) {
            AiProvider.CUSTOM -> settings.customBaseUrl.trim()
            else -> provider.defaultBaseUrl
        }.trimEnd('/')

        if (rawBaseUrl.isBlank()) {
            throw IllegalArgumentException("عنوان الخادم (Base URL) فارغ. يرجى ضبطه من قسم التخصيص.")
        }

        val apiKey = settings.apiKeyFor(provider).trim()
        if (provider.requiresKey && apiKey.isBlank()) {
            throw IllegalArgumentException(
                "يتطلب مزوّد ${provider.shortBadge} مفتاح API. أضفه من قسم التخصيص أو اختر (Open Free)."
            )
        }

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
            .header("User-Agent", "OfuqAI-Android/3.0")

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
                Log.e(TAG, "Provider $provider ($modelId) failed: HTTP ${response.code} - $errText")
                throw IllegalStateException("HTTP ${response.code} ($modelId): $friendlyErr")
            }

            val contentType = response.header("Content-Type").orEmpty().lowercase()
            if (!contentType.contains("event-stream")) {
                val raw = body.string()
                val text = parseNonStreamingCompletion(raw)
                if (text.isNotBlank()) {
                    onDelta(text)
                }
                return text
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
            return accumulated.toString()
        }
    }

    suspend fun generatePollinationsImage(
        prompt: String,
        aspectOption: ImageAspectOption,
        preferredModel: String,
        enhancePrompt: Boolean,
        negativePrompt: String,
        forcedSeed: Int? = null
    ): ImageGenerationResult = withContext(Dispatchers.IO) {
        val (width, height) = when (aspectOption) {
            ImageAspectOption.SQUARE -> 768 to 768
            ImageAspectOption.LANDSCAPE -> 768 to 432
            ImageAspectOption.PORTRAIT -> 432 to 768
            ImageAspectOption.CLASSIC_H -> 768 to 576
            ImageAspectOption.CLASSIC_V -> 576 to 768
        }
        val encodedPrompt = URLEncoder.encode(prompt.trim(), "UTF-8").replace("+", "%20")
        val seed = forcedSeed ?: Random.nextInt(1, 999_999)
        val candidateModels = (listOf(preferredModel.ifBlank { "flux" }, "flux", "zimage", "sana")).distinct()

        var lastError: Exception? = null
        for (modelId in candidateModels) {
            currentCoroutineContext().ensureActive()
            val urlBuilder = StringBuilder(
                "https://image.pollinations.ai/prompt/$encodedPrompt?width=$width&height=$height&seed=$seed&model=${URLEncoder.encode(modelId, "UTF-8")}&nologo=true&private=true"
            )
            if (enhancePrompt) {
                urlBuilder.append("&enhance=true")
            }
            if (negativePrompt.isNotBlank()) {
                val encNeg = URLEncoder.encode(negativePrompt.trim(), "UTF-8").replace("+", "%20")
                urlBuilder.append("&negative_prompt=$encNeg")
            }

            try {
                val request = Request.Builder()
                    .url(urlBuilder.toString())
                    .get()
                    .header("Accept", "image/*")
                    .header("User-Agent", "OfuqAI-Android/3.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body ?: throw IllegalStateException("رد فارغ من خادم الصور.")
                    if (!response.isSuccessful) {
                        val errBody = runCatching { body.string().take(180) }.getOrDefault("")
                        if (response.code == 429) {
                            throw IllegalStateException(
                                "وصلت إلى الحد المؤقت للصور المجانية (صورة كل ~45 ثانية بدون مفتاح). انتظر قليلاً وأعد المحاولة."
                            )
                        }
                        throw IllegalStateException("HTTP ${response.code} ($modelId): $errBody")
                    }
                    val bytes = body.bytes()
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: throw IllegalStateException("تعذر فك ترميز الصورة من النموذج ($modelId).")
                    return@withContext ImageGenerationResult(bitmap = bitmap, modelUsed = modelId, seed = seed)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (e.message?.contains("45 ثانية") == true) throw e
                Log.w(TAG, "Image model $modelId failed, trying next free model", e)
            }
        }
        throw lastError ?: IllegalStateException("تعذر توليد الصورة عبر النماذج المجانية المتاحة.")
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
