package com.example.arabvoice.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val NUTQ_BASE_URL = "https://nutq.online/api"
private const val ELEVENLABS_BASE_URL = "https://api.elevenlabs.io/v1"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

class TtsEngineClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Fetches live real Arabic regional speakers from Nutq Neural REST API.
     */
    suspend fun fetchNutqVoices(): List<VoiceSpeaker> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$NUTQ_BASE_URL/voices")
            .header("Accept", "application/json")
            .header("User-Agent", "ArabVoiceStudio/1.0")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("تعذّر تحديث أصوات نطق (HTTP ${response.code})")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) throw IOException("استجابة فارغة من خادم نطق")

            val parsedArray = when {
                body.trimStart().startsWith("[") -> JSONArray(body)
                body.trimStart().startsWith("{") -> {
                    val obj = JSONObject(body)
                    obj.optJSONArray("voices") ?: obj.optJSONArray("data") ?: JSONArray()
                }
                else -> JSONArray()
            }

            val result = mutableListOf<VoiceSpeaker>()
            val seenIds = mutableSetOf<String>()

            for (i in 0 until parsedArray.length()) {
                val item = parsedArray.optJSONObject(i) ?: continue
                val voiceId = item.optString("id").ifBlank {
                    item.optString("shortName").ifBlank { item.optString("name") }
                }.trim()
                if (voiceId.isBlank() || !voiceId.startsWith("ar-", ignoreCase = true)) continue

                val matchedDialect = ArabDialect.entries.firstOrNull {
                    voiceId.startsWith(it.localePrefix, ignoreCase = true)
                } ?: continue

                if (!seenIds.add(voiceId)) continue

                val genderRaw = item.optString("gender").lowercase()
                val labelRaw = item.optString("label").ifBlank {
                    item.optString("displayName").ifBlank {
                        item.optString("name").ifBlank { voiceId }
                    }
                }.trim()

                val isFemale = genderRaw.contains("female") ||
                    labelRaw.contains("سلمى") ||
                    labelRaw.contains("رنا") ||
                    labelRaw.contains("زارية") ||
                    labelRaw.contains("أمينة") ||
                    labelRaw.contains("منى") ||
                    labelRaw.contains("نورة") ||
                    labelRaw.contains("أماني") ||
                    voiceId.contains("Salma", true) ||
                    voiceId.contains("Rana", true) ||
                    voiceId.contains("Zariyah", true) ||
                    voiceId.contains("Amina", true) ||
                    voiceId.contains("Mouna", true) ||
                    voiceId.contains("Noura", true) ||
                    voiceId.contains("Amany", true)

                val category = if (isFemale) VoiceCategory.WOMAN else VoiceCategory.MAN
                val cleanName = if (labelRaw.contains(matchedDialect.nameAr)) labelRaw else "$labelRaw (${matchedDialect.nameAr})"

                result.add(
                    VoiceSpeaker(
                        id = "nutq_${matchedDialect.id}_${category.id}_$voiceId",
                        backendVoiceId = voiceId,
                        displayNameAr = cleanName,
                        dialect = matchedDialect,
                        category = category,
                        engine = VoiceEngine.NUTQ,
                        isNativeCategory = true,
                        noteAr = "صوت عصبي حي من نطق • لهجة ${matchedDialect.nameAr}",
                        recommendedPitch = 0,
                        recommendedSpeed = 1.0f
                    )
                )

                // Add honest youth-tuned preset derived from the real regional speaker
                val youthCategory = if (isFemale) VoiceCategory.GIRL else VoiceCategory.BOY
                val youthLabel = if (isFemale) {
                    "$labelRaw — نبرة طفلة"
                } else {
                    "$labelRaw — نبرة طفل"
                }
                result.add(
                    VoiceSpeaker(
                        id = "nutq_${matchedDialect.id}_${youthCategory.id}_$voiceId",
                        backendVoiceId = voiceId,
                        displayNameAr = youthLabel,
                        dialect = matchedDialect,
                        category = youthCategory,
                        engine = VoiceEngine.NUTQ,
                        isNativeCategory = false,
                        noteAr = "ضبط نبرة ${youthCategory.shortAr} خفيفة على صوت $labelRaw (لصوت مستقل أضف ElevenLabs)",
                        recommendedPitch = youthCategory.defaultPitchOffset,
                        recommendedSpeed = youthCategory.defaultSpeedOffset
                    )
                )
            }

            if (result.isEmpty()) {
                VoiceCatalog.defaultNutqSpeakers
            } else {
                result
            }
        }
    }

    /**
     * Fetches user's real voices (including custom/cloned/child voices) from ElevenLabs.
     */
    suspend fun fetchElevenLabsVoices(
        apiKey: String,
        preferredDialect: ArabDialect
    ): List<VoiceSpeaker> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            throw IllegalArgumentException("أدخل مفتاح ElevenLabs أولاً")
        }

        val request = Request.Builder()
            .url("$ELEVENLABS_BASE_URL/voices")
            .header("xi-api-key", trimmedKey)
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 401) {
                throw IOException("مفتاح ElevenLabs غير صالح (401)")
            }
            if (!response.isSuccessful) {
                throw IOException("فشل الاتصال بـ ElevenLabs (HTTP ${response.code})")
            }
            val body = response.body?.string().orEmpty()
            val voicesArray = JSONObject(body).optJSONArray("voices") ?: JSONArray()

            val list = mutableListOf<VoiceSpeaker>()
            for (i in 0 until voicesArray.length()) {
                val item = voicesArray.optJSONObject(i) ?: continue
                val voiceId = item.optString("voice_id").trim()
                val name = item.optString("name").trim()
                if (voiceId.isBlank() || name.isBlank()) continue

                val labels = item.optJSONObject("labels")
                val gender = labels?.optString("gender").orEmpty().lowercase()
                val age = labels?.optString("age").orEmpty().lowercase()
                val description = labels?.optString("description").orEmpty()
                val isChild = age.contains("child") || age.contains("kid") ||
                    name.contains("child", true) || name.contains("kid", true) ||
                    description.contains("child", true) || description.contains("kid", true)

                val category = when {
                    isChild && gender.contains("female") -> VoiceCategory.GIRL
                    isChild -> VoiceCategory.BOY
                    gender.contains("female") -> VoiceCategory.WOMAN
                    else -> VoiceCategory.MAN
                }

                val ageNote = listOf(age, gender).filter { it.isNotBlank() }.joinToString(" • ")
                val noteAr = buildString {
                    append("صوت ElevenLabs حقيقي يدعم جميع اللهجات العربية عبر Multilingual v2")
                    if (ageNote.isNotBlank()) append(" ($ageNote)")
                }

                list.add(
                    VoiceSpeaker(
                        id = "el_$voiceId",
                        backendVoiceId = voiceId,
                        displayNameAr = name,
                        dialect = preferredDialect,
                        category = category,
                        engine = VoiceEngine.ELEVENLABS,
                        isNativeCategory = true,
                        noteAr = noteAr,
                        previewUrl = item.optString("preview_url").takeIf { it.startsWith("http") }
                    )
                )
            }
            list
        }
    }

    /**
     * Synthesizes genuine MP3 audio bytes (`audio/mpeg`) using the speaker's real engine.
     */
    suspend fun synthesizeMp3(
        text: String,
        speaker: VoiceSpeaker,
        speed: Float,
        pitch: Int,
        elevenLabsApiKey: String,
        customServerUrl: String,
        customServerKey: String
    ): ByteArray = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            throw IllegalArgumentException("اكتب النص أولاً قبل توليد الصوت")
        }

        when (speaker.engine) {
            VoiceEngine.GEMINI_STUDIO -> throw IllegalStateException("يتم توليد أصوات ستوديو بشري عبر GeminiTtsRepository")
            VoiceEngine.NUTQ -> synthesizeNutqMp3(cleanText, speaker.backendVoiceId, speed, pitch)
            VoiceEngine.ELEVENLABS -> synthesizeElevenLabsMp3(
                text = cleanText,
                voiceId = speaker.backendVoiceId,
                apiKey = elevenLabsApiKey,
                speed = speed
            )
            VoiceEngine.CUSTOM_SERVER -> synthesizeCustomServerMp3(
                text = cleanText,
                speaker = speaker,
                speed = speed,
                pitch = pitch,
                serverUrl = customServerUrl,
                serverKey = customServerKey
            )
        }
    }

    private fun synthesizeNutqMp3(
        text: String,
        voiceId: String,
        speed: Float,
        pitch: Int
    ): ByteArray {
        val payload = JSONObject()
            .put("text", text)
            .put("voice", voiceId)
            .put("speed", speed.coerceIn(0.6f, 1.5f).toDouble())
            .put("pitch", pitch.coerceIn(-40, 40))

        val request = Request.Builder()
            .url("$NUTQ_BASE_URL/generate")
            .header("Content-Type", "application/json")
            .header("Accept", "audio/mpeg, audio/*")
            .header("User-Agent", "ArabVoiceStudio/1.0")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 429) {
                throw IOException("وصلت للحد المجاني المؤقت في نطق (20 مقطعاً كل ساعتين). انتظر قليلاً أو اربط ElevenLabs.")
            }
            if (!response.isSuccessful) {
                val errBody = response.body?.string()?.take(200).orEmpty()
                throw IOException("فشل توليد الصوت من نطق (HTTP ${response.code})${if (errBody.isNotBlank()) ": $errBody" else ""}")
            }

            val bytes = response.body?.bytes() ?: ByteArray(0)
            validateMp3Bytes(bytes, "خادم نطق")
            return bytes
        }
    }

    private fun synthesizeElevenLabsMp3(
        text: String,
        voiceId: String,
        apiKey: String,
        speed: Float
    ): ByteArray {
        val key = apiKey.trim()
        if (key.isBlank()) {
            throw IllegalStateException("أدخل مفتاح ElevenLabs من تبويب الأصوات لتوليد بهذا الصوت")
        }

        val encodedVoiceId = URLEncoder.encode(voiceId, "UTF-8")
        val voiceSettings = JSONObject()
            .put("stability", 0.45)
            .put("similarity_boost", 0.78)
            .put("style", 0.35)
            .put("use_speaker_boost", true)
            .put("speed", speed.coerceIn(0.7f, 1.2f).toDouble())

        val payload = JSONObject()
            .put("text", text)
            .put("model_id", "eleven_multilingual_v2")
            .put("voice_settings", voiceSettings)

        val request = Request.Builder()
            .url("$ELEVENLABS_BASE_URL/text-to-speech/$encodedVoiceId?output_format=mp3_44100_128")
            .header("xi-api-key", key)
            .header("Accept", "audio/mpeg")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            if (response.code == 401) {
                throw IOException("مفتاح ElevenLabs غير صحيح أو منتهي (401)")
            }
            if (response.code == 429 || response.code == 402) {
                throw IOException("رصيد أو حد طلبات ElevenLabs ممتلئ مؤقتاً (HTTP ${response.code})")
            }
            if (!response.isSuccessful) {
                val errBody = response.body?.string()?.take(200).orEmpty()
                throw IOException("فشل توليد الصوت من ElevenLabs (HTTP ${response.code}): $errBody")
            }

            val bytes = response.body?.bytes() ?: ByteArray(0)
            validateMp3Bytes(bytes, "ElevenLabs")
            return bytes
        }
    }

    private fun synthesizeCustomServerMp3(
        text: String,
        speaker: VoiceSpeaker,
        speed: Float,
        pitch: Int,
        serverUrl: String,
        serverKey: String
    ): ByteArray {
        val base = serverUrl.trim().trimEnd('/')
        if (!base.startsWith("https://") && !base.startsWith("http://")) {
            throw IllegalArgumentException("رابط الخادم الخاص غير صالح")
        }

        val payload = JSONObject()
            .put("text", text)
            .put("voice", speaker.backendVoiceId)
            .put("dialect", speaker.dialect.localePrefix)
            .put("category", speaker.category.id)
            .put("speed", speed.toDouble())
            .put("pitch", pitch)

        val builder = Request.Builder()
            .url("$base/tts")
            .header("Content-Type", "application/json")
            .header("Accept", "audio/mpeg")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))

        if (serverKey.isNotBlank()) {
            builder.header("Authorization", "Bearer ${serverKey.trim()}")
        }

        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("فشل التوليد من الخادم الخاص (HTTP ${response.code})")
            }
            val bytes = response.body?.bytes() ?: ByteArray(0)
            validateMp3Bytes(bytes, "الخادم الخاص")
            return bytes
        }
    }

    private fun validateMp3Bytes(bytes: ByteArray, sourceName: String) {
        if (bytes.size < 256) {
            throw IOException("الملف الصوتي من $sourceName فارغ أو قصير جداً")
        }
        val startsWithJson = bytes[0] == '{'.code.toByte() || bytes[0] == '<'.code.toByte()
        if (startsWithJson) {
            val preview = String(bytes.copyOfRange(0, minOf(bytes.size, 180)))
            throw IOException("استجاب $sourceName بنص خطأ بدلاً من MP3: $preview")
        }
    }
}
