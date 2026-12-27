package com.example.moodvoice.data

import android.content.Context
import com.example.moodvoice.model.ArabDialect
import com.example.moodvoice.model.CustomServerConfig
import com.example.moodvoice.model.SynthesizedAudio
import com.example.moodvoice.model.VoiceEngineSource
import com.example.moodvoice.model.VoicePersona
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class NutqQuota(
    val limit: Int,
    val used: Int,
    val remaining: Int
)

/**
 * Multi-engine, 100% honest Arabic voice synthesizer:
 * 1. Nutq Neural REST API (free, zero key, real distinct regional Arab neural voices via HTTPS).
 * 2. Optional ElevenLabs API (user's own key, real human voices from their account).
 * 3. Optional Custom OpenAI-compatible TTS Server (XTTS-v2, Fish Speech, AllTalk, Kokoro, etc.).
 */
class ArabicVoiceSynthesizer(
    @Suppress("unused") private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun synthesize(
        text: String,
        voice: VoicePersona,
        elevenLabsApiKey: String = "",
        customServer: CustomServerConfig = CustomServerConfig(),
        speedPercent: Int = 0,
        pitchHz: Int = 0
    ): Result<SynthesizedAudio> = withContext(Dispatchers.IO) {
        val cleanText = text.trim().take(2500)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("النص فارغ"))
        }

        when (voice.engineSource) {
            VoiceEngineSource.ELEVENLABS -> {
                val key = elevenLabsApiKey.trim()
                if (key.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("أدخل مفتاح ElevenLabs API لاستخدام هذا الصوت"))
                }
                synthesizeElevenLabs(cleanText, voice, key)
            }

            VoiceEngineSource.CUSTOM_SERVER -> {
                synthesizeCustomServer(cleanText, voice, customServer)
            }

            VoiceEngineSource.EDGE_NEURAL -> {
                synthesizeViaNutq(
                    text = cleanText,
                    voice = voice,
                    speedPercent = speedPercent.coerceIn(-40, 40),
                    pitchHz = pitchHz.coerceIn(-30, 30)
                )
            }
        }
    }

    suspend fun fetchNutqQuota(): NutqQuota? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://nutq.online/api/quota")
                .header("Accept", "application/json")
                .header("User-Agent", "MoodVoice/1.0 (Android)")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val json = JSONObject(resp.body?.string().orEmpty())
                NutqQuota(
                    limit = json.optInt("limit", 20),
                    used = json.optInt("used", 0),
                    remaining = json.optInt("remaining", 0)
                )
            }
        }.getOrNull()
    }

    suspend fun fetchNutqVoices(): Result<List<VoicePersona>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://nutq.online/api/voices")
                .header("Accept", "application/json")
                .header("User-Agent", "MoodVoice/1.0 (Android)")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("فشل جلب قائمة الأصوات من Nutq (HTTP ${resp.code})")
                val arr = parseVoicesJsonArray(body) ?: error("تنسيق قائمة الأصوات غير متوقع")
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val voiceId = o.optString("id")
                            .ifBlank { o.optString("short_name") }
                            .ifBlank { o.optString("ShortName") }
                            .ifBlank { o.optString("voice") }
                        if (voiceId.isBlank()) continue
                        val name = o.optString("name_ar")
                            .ifBlank { o.optString("name") }
                            .ifBlank { voiceId }
                        val locale = o.optString("locale")
                            .ifBlank { o.optString("lang") }
                            .ifBlank { voiceId.take(5) }
                        val genderStr = o.optString("gender").lowercase()
                        val isFemale = genderStr.isBlank() || genderStr.contains("female") || genderStr.contains("أنثى")
                        val dialect = ArabDialect.fromLocalePrefix(locale) ?: ArabDialect.fromLocalePrefix(voiceId)
                        val dialectLabel = dialect?.labelAr ?: o.optString("dialect").ifBlank { locale }
                        val sub = "$dialectLabel • ${if (isFemale) "صوت أنثوي" else "صوت رجالي"}"
                        add(
                            VoicePersona(
                                id = "nutq:$voiceId",
                                nameAr = name,
                                subtitleAr = sub,
                                dialect = dialect,
                                engineSource = VoiceEngineSource.EDGE_NEURAL,
                                engineVoiceId = voiceId,
                                localeTag = locale,
                                sampleText = dialect?.sampleGreeting
                                    ?: "أهلاً بك، هذه تجربة صوتية حقيقية بصوت $name.",
                                isFemale = isFemale
                            )
                        )
                    }
                }.sortedByDescending { it.isFemale }
            }
        }
    }

    private fun parseVoicesJsonArray(raw: String): JSONArray? = runCatching {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val obj = JSONObject(trimmed)
            obj.optJSONArray("voices") ?: obj.optJSONArray("data") ?: obj.optJSONArray("results")
        }
    }.getOrNull()

    private fun synthesizeViaNutq(
        text: String,
        voice: VoicePersona,
        speedPercent: Int,
        pitchHz: Int
    ): Result<SynthesizedAudio> = runCatching {
        val payload = JSONObject().apply {
            put("text", text)
            put("voice", voice.engineVoiceId)
            put("speed", speedPercent)
            put("pitch", pitchHz)
        }
        val req = Request.Builder()
            .url("https://nutq.online/api/generate")
            .header("Content-Type", "application/json; charset=utf-8")
            .header("Accept", "audio/mpeg, application/json")
            .header("User-Agent", "MoodVoice/1.0 (Android)")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val contentType = resp.header("Content-Type").orEmpty()
            if (resp.code == 429) {
                val retryAfter = resp.header("Retry-After").orEmpty()
                val hint = if (retryAfter.isNotBlank()) "انتظر $retryAfter ثانية" else "انتظر قليلاً ثم أعد المحاولة"
                error("وصلت للحد المجاني المؤقت (20 مقطع كل ساعتين). $hint أو استخدم حزمك المخصّصة / ElevenLabs.")
            }
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                val apiMsg = runCatching {
                    JSONObject(errBody).let { j -> j.optString("error").ifBlank { j.optString("message") } }
                }.getOrNull()
                error(apiMsg?.takeIf { it.isNotBlank() } ?: "فشل توليد الصوت من Nutq (HTTP ${resp.code})")
            }
            if (!contentType.contains("audio", ignoreCase = true) && contentType.contains("json", ignoreCase = true)) {
                val errBody = resp.body?.string().orEmpty()
                error("رد غير متوقع من الخادم: $errBody")
            }
            val bytes = resp.body?.bytes() ?: error("ملف الصوت الناتج فارغ")
            if (bytes.size < 256) error("ملف الصوت الناتج قصير جداً")
            SynthesizedAudio(
                bytes = bytes,
                extension = "mp3",
                mimeType = "audio/mpeg",
                engineLabelAr = "Nutq Neural • ${voice.engineVoiceId}"
            )
        }
    }

    private fun synthesizeCustomServer(
        text: String,
        voice: VoicePersona,
        cfg: CustomServerConfig
    ): Result<SynthesizedAudio> = runCatching {
        val base = cfg.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) error("أدخل رابط الخادم الصوتي المخصّص أولاً")
        val endpoint = if (base.endsWith("/audio/speech")) base else "$base/v1/audio/speech"
        val payload = JSONObject().apply {
            put("model", cfg.modelName.ifBlank { "tts-1" })
            put("input", text)
            put("voice", voice.engineVoiceId)
            put("response_format", "mp3")
        }
        val reqBuilder = Request.Builder()
            .url(endpoint)
            .header("Content-Type", "application/json; charset=utf-8")
            .header("Accept", "audio/mpeg, audio/ogg, audio/wav, */*")
            .post(payload.toString().toRequestBody(jsonMedia))
        if (cfg.apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${cfg.apiKey.trim()}")
        }
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("خادم الصوت المخصّص أعاد HTTP ${resp.code}: ${resp.body?.string().orEmpty().take(180)}")
            }
            val bytes = resp.body?.bytes() ?: error("ملف الصوت فارغ من الخادم المخصّص")
            if (bytes.size < 256) error("ملف الصوت قصير جداً")
            SynthesizedAudio(
                bytes = bytes,
                extension = "mp3",
                mimeType = "audio/mpeg",
                engineLabelAr = "خادم مخصّص • ${voice.nameAr}"
            )
        }
    }

    suspend fun fetchElevenLabsVoices(apiKey: String): Result<List<VoicePersona>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) error("مفتاح API فارغ")
            val req = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices")
                .header("xi-api-key", cleanKey)
                .header("Accept", "application/json")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val detail = runCatching { JSONObject(body).optJSONObject("detail")?.optString("message") }.getOrNull()
                    error(detail?.takeIf { it.isNotBlank() } ?: "HTTP ${resp.code} — تأكد من صحة مفتاح ElevenLabs")
                }
                val json = JSONObject(body)
                val arr = json.optJSONArray("voices") ?: error("لم يتم العثور على أصوات في الحساب")
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val vid = o.optString("voice_id")
                        val name = o.optString("name").ifBlank { vid }
                        val labels = o.optJSONObject("labels")
                        val gender = labels?.optString("gender").orEmpty()
                        val accent = labels?.optString("accent").orEmpty()
                        val desc = labels?.optString("description").orEmpty()
                        val sub = listOf(gender, accent, desc).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "ElevenLabs" }
                        if (vid.isNotBlank()) {
                            add(
                                VoicePersona(
                                    id = "11:$vid",
                                    nameAr = name,
                                    subtitleAr = sub,
                                    dialect = null,
                                    engineSource = VoiceEngineSource.ELEVENLABS,
                                    engineVoiceId = vid,
                                    localeTag = "ar",
                                    sampleText = "أهلاً بك، هذه تجربة حقيقية بصوت $name من حسابك على ElevenLabs.",
                                    isFemale = !gender.equals("male", ignoreCase = true)
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun synthesizeElevenLabs(text: String, voice: VoicePersona, apiKey: String): Result<SynthesizedAudio> =
        runCatching {
            val payload = JSONObject().apply {
                put("text", text)
                put("model_id", "eleven_multilingual_v2")
                put("voice_settings", JSONObject().apply {
                    put("stability", 0.5)
                    put("similarity_boost", 0.78)
                })
            }
            val req = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/${voice.engineVoiceId}?output_format=mp3_44100_128")
                .header("xi-api-key", apiKey)
                .header("Accept", "audio/mpeg")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errBody = resp.body?.string().orEmpty()
                    val msg = runCatching { JSONObject(errBody).optJSONObject("detail")?.optString("message") }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "ElevenLabs HTTP ${resp.code}")
                }
                val bytes = resp.body?.bytes() ?: error("ملف صوت فارغ من ElevenLabs")
                if (bytes.size < 256) error("ملف الصوت قصير جداً")
                SynthesizedAudio(
                    bytes = bytes,
                    extension = "mp3",
                    mimeType = "audio/mpeg",
                    engineLabelAr = "ElevenLabs • ${voice.nameAr}"
                )
            }
        }

    suspend fun cloneVoiceElevenLabs(
        apiKey: String,
        name: String,
        audioFile: File,
        mimeType: String = "audio/ogg"
    ): Result<VoicePersona> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) error("أدخل مفتاح ElevenLabs API أولاً داخل تبويب الأصوات")
            if (!audioFile.exists() || audioFile.length() < 1024) error("ملف العيّنة الصوتية غير صالح أو قصير جداً")
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("name", name.trim().ifBlank { "MoodVoice Clone" })
                .addFormDataPart("description", "Cloned via Mood Voice Android app with user consent")
                .addFormDataPart("files", audioFile.name, audioFile.asRequestBody(mimeType.toMediaType()))
                .build()
            val req = Request.Builder()
                .url("https://api.elevenlabs.io/v1/voices/add")
                .header("xi-api-key", cleanKey)
                .header("Accept", "application/json")
                .post(body)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val respText = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching {
                        JSONObject(respText).optJSONObject("detail")?.optString("message")
                            ?: JSONObject(respText).optString("message")
                    }.getOrNull()
                    error(msg?.takeIf { it.isNotBlank() } ?: "فشل الاستنساخ على ElevenLabs (HTTP ${resp.code})")
                }
                val json = JSONObject(respText)
                val voiceId = json.optString("voice_id").takeIf { it.isNotBlank() }
                    ?: error("لم يُرجع ElevenLabs معرّف voice_id")
                val safeName = name.trim().ifBlank { voiceId }
                VoicePersona(
                    id = "11:$voiceId",
                    nameAr = safeName,
                    subtitleAr = "صوت مستنسخ حقيقي • ElevenLabs",
                    dialect = null,
                    engineSource = VoiceEngineSource.ELEVENLABS,
                    engineVoiceId = voiceId,
                    localeTag = "ar",
                    sampleText = "أهلاً بك، هذه تجربة حقيقية بصوت $safeName المستنسخ عبر ElevenLabs."
                )
            }
        }
    }

    suspend fun cloneVoiceCustomServer(
        cfg: CustomServerConfig,
        name: String,
        audioFile: File,
        mimeType: String = "audio/ogg"
    ): Result<VoicePersona> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cfg.baseUrl.trim().trimEnd('/')
            if (!cfg.enabled || base.isBlank()) error("فعّل الخادم الصوتي المخصّص وأدخل الرابط أولاً")
            if (!audioFile.exists() || audioFile.length() < 1024) error("ملف العيّنة الصوتية غير صالح أو قصير جداً")
            val endpoint = when {
                base.endsWith("/clone") -> base
                base.endsWith("/v1/audio/speech") -> base.removeSuffix("/v1/audio/speech") + "/v1/voices/clone"
                else -> "$base/v1/voices/clone"
            }
            val safeName = name.trim().ifBlank { "voice_${System.currentTimeMillis() % 10000}" }
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("name", safeName)
                .addFormDataPart("language", "ar")
                .addFormDataPart("file", audioFile.name, audioFile.asRequestBody(mimeType.toMediaType()))
                .build()
            val reqBuilder = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/json")
                .post(body)
            if (cfg.apiKey.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${cfg.apiKey.trim()}")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val respText = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("خادم الاستنساخ أعاد HTTP ${resp.code}: ${respText.take(160)}")
                }
                val json = runCatching { JSONObject(respText) }.getOrNull()
                val voiceId = json?.optString("voice_id")
                    ?.ifBlank { json.optString("id") }
                    ?.ifBlank { json.optString("voice") }
                    ?.ifBlank { safeName }
                    ?: safeName
                VoicePersona(
                    id = "custom_srv:$voiceId",
                    nameAr = safeName,
                    subtitleAr = "صوت مستنسخ • خادم مخصّص",
                    dialect = null,
                    engineSource = VoiceEngineSource.CUSTOM_SERVER,
                    engineVoiceId = voiceId,
                    localeTag = "ar",
                    sampleText = "أهلاً بك، هذه تجربة حقيقية بصوت $safeName المستنسخ على خادمك الخاص."
                )
            }
        }
    }
}

