package com.example.moodvoice.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.moodvoice.model.ArabDialect
import com.example.moodvoice.model.ArabicVoiceCatalog
import com.example.moodvoice.model.CustomAudioClip
import com.example.moodvoice.model.CustomServerConfig
import com.example.moodvoice.model.CustomVoicePack
import com.example.moodvoice.model.VoiceEngineSource
import com.example.moodvoice.model.VoicePersona
import com.example.moodvoice.model.VoiceSample
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.moodVoiceDataStore by preferencesDataStore(name = "mood_voice_prefs")

data class StoredVoiceSettings(
    val botToken: String = "",
    val botUsername: String = "",
    val elevenLabsApiKey: String = "",
    val elevenVoices: List<VoicePersona> = emptyList(),
    val syncedNutqVoices: List<VoicePersona> = emptyList(),
    val customPacks: List<CustomVoicePack> = emptyList(),
    val voiceSamples: List<VoiceSample> = emptyList(),
    val customServer: CustomServerConfig = CustomServerConfig(),
    val defaultVoiceId: String = ArabicVoiceCatalog.defaultVoice.id,
    val speedPercent: Int = 0,
    val pitchHz: Int = 0,
    val totalVoicesSent: Int = 0,
    val userSelections: Map<String, String> = emptyMap()
)

class VoicePrefsStore(private val context: Context) {
    private object Keys {
        val BOT_TOKEN = stringPreferencesKey("bot_token")
        val BOT_USERNAME = stringPreferencesKey("bot_username")
        val ELEVEN_KEY = stringPreferencesKey("elevenlabs_api_key")
        val ELEVEN_VOICES = stringPreferencesKey("elevenlabs_voices_json")
        val NUTQ_VOICES = stringPreferencesKey("nutq_voices_json")
        val CUSTOM_PACKS = stringPreferencesKey("custom_packs_json")
        val VOICE_SAMPLES = stringPreferencesKey("voice_samples_json")
        val SRV_ENABLED = booleanPreferencesKey("custom_srv_enabled")
        val SRV_URL = stringPreferencesKey("custom_srv_url")
        val SRV_KEY = stringPreferencesKey("custom_srv_key")
        val SRV_MODEL = stringPreferencesKey("custom_srv_model")
        val SRV_VOICES = stringPreferencesKey("custom_srv_voices")
        val DEFAULT_VOICE = stringPreferencesKey("default_voice_id")
        val SPEED_PERCENT = intPreferencesKey("speed_percent")
        val PITCH_HZ = intPreferencesKey("pitch_hz")
        val TOTAL_SENT = intPreferencesKey("total_voices_sent")
        val USER_SELECTIONS = stringPreferencesKey("user_voice_selections_json")
    }

    val settingsFlow: Flow<StoredVoiceSettings> = context.moodVoiceDataStore.data.map { p ->
        StoredVoiceSettings(
            botToken = p[Keys.BOT_TOKEN].orEmpty(),
            botUsername = p[Keys.BOT_USERNAME].orEmpty(),
            elevenLabsApiKey = p[Keys.ELEVEN_KEY].orEmpty(),
            elevenVoices = decodeRemoteVoices(p[Keys.ELEVEN_VOICES].orEmpty(), VoiceEngineSource.ELEVENLABS),
            syncedNutqVoices = decodeRemoteVoices(p[Keys.NUTQ_VOICES].orEmpty(), VoiceEngineSource.EDGE_NEURAL),
            customPacks = decodePacks(p[Keys.CUSTOM_PACKS].orEmpty()),
            voiceSamples = decodeSamples(p[Keys.VOICE_SAMPLES].orEmpty()),
            customServer = CustomServerConfig(
                enabled = p[Keys.SRV_ENABLED] ?: false,
                baseUrl = p[Keys.SRV_URL].orEmpty(),
                apiKey = p[Keys.SRV_KEY].orEmpty(),
                modelName = p[Keys.SRV_MODEL].orEmpty().ifBlank { "tts-1" },
                voiceNamesCsv = p[Keys.SRV_VOICES].orEmpty()
            ),
            defaultVoiceId = p[Keys.DEFAULT_VOICE] ?: ArabicVoiceCatalog.defaultVoice.id,
            speedPercent = p[Keys.SPEED_PERCENT] ?: 0,
            pitchHz = p[Keys.PITCH_HZ] ?: 0,
            totalVoicesSent = p[Keys.TOTAL_SENT] ?: 0,
            userSelections = decodeMap(p[Keys.USER_SELECTIONS].orEmpty())
        )
    }

    suspend fun getSnapshot(): StoredVoiceSettings = settingsFlow.first()

    suspend fun saveBotToken(token: String, username: String = "") {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.BOT_TOKEN] = token.trim()
            if (username.isNotBlank()) p[Keys.BOT_USERNAME] = username
        }
    }

    suspend fun saveElevenLabs(apiKey: String, voices: List<VoicePersona>) {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.ELEVEN_KEY] = apiKey.trim()
            p[Keys.ELEVEN_VOICES] = encodeRemoteVoices(voices)
        }
    }

    suspend fun clearElevenLabs() {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.ELEVEN_KEY] = ""
            p[Keys.ELEVEN_VOICES] = ""
        }
    }

    suspend fun saveSyncedNutqVoices(voices: List<VoicePersona>) {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.NUTQ_VOICES] = encodeRemoteVoices(voices)
        }
    }

    suspend fun saveCustomPacks(packs: List<CustomVoicePack>) {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.CUSTOM_PACKS] = encodePacks(packs)
        }
    }

    suspend fun saveVoiceSamples(samples: List<VoiceSample>) {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.VOICE_SAMPLES] = encodeSamples(samples)
        }
    }

    suspend fun upsertVoiceSample(sample: VoiceSample) {
        context.moodVoiceDataStore.edit { p ->
            val current = decodeSamples(p[Keys.VOICE_SAMPLES].orEmpty()).filterNot { it.id == sample.id }
            p[Keys.VOICE_SAMPLES] = encodeSamples(listOf(sample) + current)
        }
    }

    suspend fun upsertElevenVoice(voice: VoicePersona) {
        context.moodVoiceDataStore.edit { p ->
            val current = decodeRemoteVoices(p[Keys.ELEVEN_VOICES].orEmpty(), VoiceEngineSource.ELEVENLABS)
                .filterNot { it.id == voice.id }
            p[Keys.ELEVEN_VOICES] = encodeRemoteVoices(listOf(voice) + current)
        }
    }

    suspend fun addCustomServerVoiceName(voiceName: String) {
        val clean = voiceName.trim()
        if (clean.isEmpty()) return
        context.moodVoiceDataStore.edit { p ->
            val current = p[Keys.SRV_VOICES].orEmpty()
                .split(",", "\n", "،")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (clean !in current) {
                p[Keys.SRV_VOICES] = (listOf(clean) + current).joinToString(", ")
            }
        }
    }

    suspend fun saveCustomServer(cfg: CustomServerConfig) {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.SRV_ENABLED] = cfg.enabled
            p[Keys.SRV_URL] = cfg.baseUrl.trim()
            p[Keys.SRV_KEY] = cfg.apiKey.trim()
            p[Keys.SRV_MODEL] = cfg.modelName.trim().ifBlank { "tts-1" }
            p[Keys.SRV_VOICES] = cfg.voiceNamesCsv.trim()
        }
    }

    suspend fun saveSpeedAndPitch(speed: Int, pitch: Int) {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.SPEED_PERCENT] = speed.coerceIn(-35, 35)
            p[Keys.PITCH_HZ] = pitch.coerceIn(-25, 25)
        }
    }

    suspend fun setDefaultVoice(voiceId: String) {
        context.moodVoiceDataStore.edit { p ->
            p[Keys.DEFAULT_VOICE] = voiceId
        }
    }

    suspend fun setUserVoice(chatId: Long, voiceId: String) {
        context.moodVoiceDataStore.edit { p ->
            val current = decodeMap(p[Keys.USER_SELECTIONS].orEmpty()).toMutableMap()
            current[chatId.toString()] = voiceId
            p[Keys.USER_SELECTIONS] = encodeMap(current)
        }
    }

    suspend fun incrementVoicesSent(): Int {
        var newVal = 0
        context.moodVoiceDataStore.edit { p ->
            newVal = (p[Keys.TOTAL_SENT] ?: 0) + 1
            p[Keys.TOTAL_SENT] = newVal
        }
        return newVal
    }

    private fun encodeMap(map: Map<String, String>): String = JSONObject().apply {
        map.forEach { (k, v) -> put(k, v) }
    }.toString()

    private fun decodeMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeRemoteVoices(voices: List<VoicePersona>): String = JSONArray().apply {
        voices.forEach { v ->
            put(JSONObject().apply {
                put("id", v.id)
                put("name", v.nameAr)
                put("subtitle", v.subtitleAr)
                put("voiceId", v.engineVoiceId)
                put("locale", v.localeTag)
                put("dialectCode", v.dialect?.code.orEmpty())
                put("isFemale", v.isFemale)
            })
        }
    }.toString()

    private fun decodeRemoteVoices(raw: String, source: VoiceEngineSource): List<VoicePersona> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val vid = o.optString("voiceId")
                    if (vid.isNotBlank()) {
                        val dCode = o.optString("dialectCode")
                        val dialect = dCode.takeIf { it.isNotBlank() }?.let { ArabDialect.fromCode(it) }
                        add(
                            VoicePersona(
                                id = o.optString("id").ifBlank { "${source.name}:$vid" },
                                nameAr = o.optString("name").ifBlank { vid },
                                subtitleAr = o.optString("subtitle").ifBlank { source.labelAr },
                                dialect = dialect,
                                engineSource = source,
                                engineVoiceId = vid,
                                localeTag = o.optString("locale").ifBlank { "ar" },
                                sampleText = dialect?.sampleGreeting
                                    ?: "أهلاً بك، هذه تجربة حقيقية بصوت ${o.optString("name").ifBlank { vid }}.",
                                isFemale = o.optBoolean("isFemale", true)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePacks(packs: List<CustomVoicePack>): String = JSONArray().apply {
        packs.forEach { pack ->
            put(JSONObject().apply {
                put("id", pack.id)
                put("name", pack.name)
                put("desc", pack.description)
                put("createdAtMs", pack.createdAtMs)
                put("clips", JSONArray().apply {
                    pack.clips.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("title", c.title)
                            put("filePath", c.filePath)
                            put("ext", c.extension)
                            put("mime", c.mimeType)
                        })
                    }
                })
            })
        }
    }.toString()

    private fun decodePacks(raw: String): List<CustomVoicePack> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val po = arr.getJSONObject(i)
                    val ca = po.optJSONArray("clips") ?: JSONArray()
                    val clips = buildList {
                        for (j in 0 until ca.length()) {
                            val co = ca.getJSONObject(j)
                            val path = co.optString("filePath")
                            if (path.isNotBlank()) {
                                add(
                                    CustomAudioClip(
                                        id = co.optString("id"),
                                        title = co.optString("title"),
                                        filePath = path,
                                        extension = co.optString("ext", "mp3"),
                                        mimeType = co.optString("mime", "audio/mpeg")
                                    )
                                )
                            }
                        }
                    }
                    add(
                        CustomVoicePack(
                            id = po.optString("id"),
                            name = po.optString("name"),
                            description = po.optString("desc"),
                            clips = clips,
                            createdAtMs = po.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSamples(samples: List<VoiceSample>): String = JSONArray().apply {
        samples.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("filePath", s.filePath)
                put("ext", s.extension)
                put("mime", s.mimeType)
                put("dur", s.durationSec)
                put("source", s.source)
                put("clonedId", s.clonedVoiceId)
                put("clonedEngine", s.clonedEngine)
                put("createdAtMs", s.createdAtMs)
            })
        }
    }.toString()

    private fun decodeSamples(raw: String): List<VoiceSample> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val path = o.optString("filePath")
                    if (path.isNotBlank()) {
                        add(
                            VoiceSample(
                                id = o.optString("id"),
                                name = o.optString("name").ifBlank { "عيّنة صوتية" },
                                filePath = path,
                                extension = o.optString("ext", "ogg"),
                                mimeType = o.optString("mime", "audio/ogg"),
                                durationSec = o.optInt("dur", 0),
                                source = o.optString("source", "device"),
                                clonedVoiceId = o.optString("clonedId"),
                                clonedEngine = o.optString("clonedEngine"),
                                createdAtMs = o.optLong("createdAtMs", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

