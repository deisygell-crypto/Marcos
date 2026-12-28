package com.example.arabvoice.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.arabVoiceDataStore by preferencesDataStore(name = "arab_voice_prefs")

class PrefsStore(private val context: Context) {

    private object Keys {
        val DIALECT = stringPreferencesKey("dialect")
        val CATEGORY = stringPreferencesKey("category")
        val SPEAKER_ID = stringPreferencesKey("speaker_id")
        val TONE = stringPreferencesKey("tone")
        val PREFER_STUDIO_AI = booleanPreferencesKey("prefer_studio_ai")
        val MIGRATED_STUDIO_V2 = booleanPreferencesKey("migrated_studio_v2")
        val AUTO_REWRITE = booleanPreferencesKey("auto_rewrite")
        val SPEED = floatPreferencesKey("speed")
        val PITCH = intPreferencesKey("pitch")
        val OUTPUT_FOLDER_URI = stringPreferencesKey("output_folder_uri")
        val OUTPUT_FOLDER_LABEL = stringPreferencesKey("output_folder_label")
        val ELEVENLABS_API_KEY = stringPreferencesKey("elevenlabs_api_key")
        val CUSTOM_SERVER_URL = stringPreferencesKey("custom_server_url")
        val CUSTOM_SERVER_KEY = stringPreferencesKey("custom_server_key")
        val CLIPS_JSON = stringPreferencesKey("clips_json")
    }

    val settingsFlow: Flow<AppSettings> = context.arabVoiceDataStore.data.map { prefs ->
        AppSettings(
            selectedDialect = ArabDialect.fromId(prefs[Keys.DIALECT] ?: ArabDialect.EGYPT.id),
            selectedCategory = VoiceCategory.fromId(prefs[Keys.CATEGORY] ?: VoiceCategory.WOMAN.id),
            selectedSpeakerId = prefs[Keys.SPEAKER_ID].orEmpty(),
            selectedTone = ToneStyle.fromId(prefs[Keys.TONE] ?: ToneStyle.NORMAL.id),
            preferStudioAiVoice = prefs[Keys.PREFER_STUDIO_AI] ?: true,
            autoDialectRewrite = prefs[Keys.AUTO_REWRITE] ?: true,
            speed = prefs[Keys.SPEED] ?: 1.0f,
            pitch = prefs[Keys.PITCH] ?: 0,
            outputFolderUri = prefs[Keys.OUTPUT_FOLDER_URI].orEmpty(),
            outputFolderLabel = prefs[Keys.OUTPUT_FOLDER_LABEL].orEmpty(),
            elevenLabsApiKey = prefs[Keys.ELEVENLABS_API_KEY].orEmpty(),
            customServerUrl = prefs[Keys.CUSTOM_SERVER_URL].orEmpty(),
            customServerKey = prefs[Keys.CUSTOM_SERVER_KEY].orEmpty(),
            clips = parseClips(prefs[Keys.CLIPS_JSON].orEmpty())
        )
    }

    suspend fun updateSelection(
        dialect: ArabDialect,
        category: VoiceCategory,
        speakerId: String,
        tone: ToneStyle,
        speed: Float,
        pitch: Int
    ) {
        context.arabVoiceDataStore.edit { prefs ->
            prefs[Keys.DIALECT] = dialect.id
            prefs[Keys.CATEGORY] = category.id
            prefs[Keys.SPEAKER_ID] = speakerId
            prefs[Keys.TONE] = tone.id
            prefs[Keys.SPEED] = speed
            prefs[Keys.PITCH] = pitch
        }
    }

    suspend fun setPreferStudioAiVoice(enabled: Boolean) {
        context.arabVoiceDataStore.edit { prefs ->
            prefs[Keys.PREFER_STUDIO_AI] = enabled
            prefs[Keys.MIGRATED_STUDIO_V2] = true
        }
    }

    suspend fun needsStudioV2Migration(): Boolean {
        var result = false
        context.arabVoiceDataStore.edit { prefs ->
            result = !(prefs[Keys.MIGRATED_STUDIO_V2] ?: false)
            if (result) {
                prefs[Keys.MIGRATED_STUDIO_V2] = true
                prefs[Keys.PREFER_STUDIO_AI] = true
            }
        }
        return result
    }

    suspend fun setAutoDialectRewrite(enabled: Boolean) {
        context.arabVoiceDataStore.edit { prefs ->
            prefs[Keys.AUTO_REWRITE] = enabled
        }
    }

    suspend fun saveOutputFolder(uri: String, label: String) {
        context.arabVoiceDataStore.edit { prefs ->
            prefs[Keys.OUTPUT_FOLDER_URI] = uri
            prefs[Keys.OUTPUT_FOLDER_LABEL] = label
        }
    }

    suspend fun saveElevenLabsKey(key: String) {
        context.arabVoiceDataStore.edit { prefs ->
            prefs[Keys.ELEVENLABS_API_KEY] = key.trim()
        }
    }

    suspend fun saveCustomServer(url: String, key: String) {
        context.arabVoiceDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_SERVER_URL] = url.trim()
            prefs[Keys.CUSTOM_SERVER_KEY] = key.trim()
        }
    }

    suspend fun saveClips(clips: List<VoiceClipRecord>) {
        val serialized = serializeClips(clips.take(60))
        context.arabVoiceDataStore.edit { prefs ->
            prefs[Keys.CLIPS_JSON] = serialized
        }
    }

    private fun serializeClips(clips: List<VoiceClipRecord>): String {
        val arr = JSONArray()
        for (clip in clips) {
            arr.put(
                JSONObject()
                    .put("id", clip.id)
                    .put("title", clip.title)
                    .put("text", clip.text)
                    .put("originalText", clip.originalText)
                    .put("dialectId", clip.dialectId)
                    .put("categoryId", clip.categoryId)
                    .put("toneId", clip.toneId)
                    .put("speakerName", clip.speakerName)
                    .put("speakerBackendId", clip.speakerBackendId)
                    .put("engineLabel", clip.engineLabel)
                    .put("filePath", clip.filePath)
                    .put("mimeType", clip.mimeType)
                    .put("sizeBytes", clip.sizeBytes)
                    .put("durationMs", clip.durationMs)
                    .put("savedFolderUri", clip.savedFolderUri.orEmpty())
                    .put("savedFolderLabel", clip.savedFolderLabel.orEmpty())
                    .put("createdAtMs", clip.createdAtMs)
            )
        }
        return arr.toString()
    }

    private fun parseClips(raw: String): List<VoiceClipRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val path = o.optString("filePath")
                    val defaultMime = if (path.endsWith(".wav", ignoreCase = true)) "audio/wav" else "audio/mpeg"
                    add(
                        VoiceClipRecord(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            text = o.optString("text"),
                            originalText = o.optString("originalText"),
                            dialectId = o.optString("dialectId", ArabDialect.EGYPT.id),
                            categoryId = o.optString("categoryId", VoiceCategory.WOMAN.id),
                            toneId = o.optString("toneId", ToneStyle.NORMAL.id),
                            speakerName = o.optString("speakerName"),
                            speakerBackendId = o.optString("speakerBackendId"),
                            engineLabel = o.optString("engineLabel"),
                            filePath = path,
                            mimeType = o.optString("mimeType", defaultMime),
                            sizeBytes = o.optLong("sizeBytes"),
                            durationMs = o.optInt("durationMs"),
                            savedFolderUri = o.optString("savedFolderUri").takeIf { it.isNotBlank() },
                            savedFolderLabel = o.optString("savedFolderLabel").takeIf { it.isNotBlank() },
                            createdAtMs = o.optLong("createdAtMs")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
