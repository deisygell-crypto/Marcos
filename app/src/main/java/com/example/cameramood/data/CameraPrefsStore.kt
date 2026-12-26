package com.example.cameramood.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.cameramood.model.GridMode
import com.example.cameramood.model.MoodProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cameraMoodPrefs by preferencesDataStore(name = "camera_mood_prefs")

data class CameraSettings(
    val gridMode: GridMode = GridMode.THIRDS,
    val showLevel: Boolean = true,
    val mirrorFrontCamera: Boolean = true,
    val exifFrameByDefault: Boolean = false,
    val watermarkTitle: String = "كاميرة مود • Camera Mood",
    val defaultMoodId: String = MoodProfile.IPHONE_NATURAL.id,
    val preferHardwareExtensions: Boolean = true,
    val showHistogramInPro: Boolean = true
)

class CameraPrefsStore(private val context: Context) {
    private object Keys {
        val GRID = stringPreferencesKey("grid_mode")
        val LEVEL = booleanPreferencesKey("show_level")
        val MIRROR_FRONT = booleanPreferencesKey("mirror_front")
        val EXIF_FRAME = booleanPreferencesKey("exif_frame_default")
        val WATERMARK_TITLE = stringPreferencesKey("watermark_title")
        val DEFAULT_MOOD = stringPreferencesKey("default_mood")
        val HW_EXT = booleanPreferencesKey("prefer_hw_ext")
        val PRO_HIST = booleanPreferencesKey("pro_histogram")
    }

    val settingsFlow: Flow<CameraSettings> = context.cameraMoodPrefs.data.map { p ->
        val grid = runCatching { GridMode.valueOf(p[Keys.GRID] ?: GridMode.THIRDS.name) }
            .getOrDefault(GridMode.THIRDS)
        CameraSettings(
            gridMode = grid,
            showLevel = p[Keys.LEVEL] ?: true,
            mirrorFrontCamera = p[Keys.MIRROR_FRONT] ?: true,
            exifFrameByDefault = p[Keys.EXIF_FRAME] ?: false,
            watermarkTitle = p[Keys.WATERMARK_TITLE]?.ifBlank { "كاميرة مود • Camera Mood" } ?: "كاميرة مود • Camera Mood",
            defaultMoodId = p[Keys.DEFAULT_MOOD] ?: MoodProfile.IPHONE_NATURAL.id,
            preferHardwareExtensions = p[Keys.HW_EXT] ?: true,
            showHistogramInPro = p[Keys.PRO_HIST] ?: true
        )
    }

    suspend fun setGridMode(mode: GridMode) {
        context.cameraMoodPrefs.edit { it[Keys.GRID] = mode.name }
    }

    suspend fun setShowLevel(enabled: Boolean) {
        context.cameraMoodPrefs.edit { it[Keys.LEVEL] = enabled }
    }

    suspend fun setMirrorFront(enabled: Boolean) {
        context.cameraMoodPrefs.edit { it[Keys.MIRROR_FRONT] = enabled }
    }

    suspend fun setExifFrameDefault(enabled: Boolean) {
        context.cameraMoodPrefs.edit { it[Keys.EXIF_FRAME] = enabled }
    }

    suspend fun setWatermarkTitle(title: String) {
        context.cameraMoodPrefs.edit { it[Keys.WATERMARK_TITLE] = title.take(36) }
    }

    suspend fun setDefaultMood(id: String) {
        context.cameraMoodPrefs.edit { it[Keys.DEFAULT_MOOD] = id }
    }

    suspend fun setPreferHardwareExtensions(enabled: Boolean) {
        context.cameraMoodPrefs.edit { it[Keys.HW_EXT] = enabled }
    }

    suspend fun setShowHistogram(enabled: Boolean) {
        context.cameraMoodPrefs.edit { it[Keys.PRO_HIST] = enabled }
    }
}
