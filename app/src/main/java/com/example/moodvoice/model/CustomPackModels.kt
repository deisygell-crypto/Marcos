package com.example.moodvoice.model

import java.util.UUID

data class CustomAudioClip(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val filePath: String,
    val extension: String,
    val mimeType: String
)

data class CustomVoicePack(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val clips: List<CustomAudioClip> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

data class CustomServerConfig(
    val enabled: Boolean = false,
    val baseUrl: String = "",
    val apiKey: String = "",
    val modelName: String = "tts-1",
    val voiceNamesCsv: String = ""
) {
    fun parsedVoices(): List<VoicePersona> {
        if (!enabled || baseUrl.isBlank()) return emptyList()
        return voiceNamesCsv
            .split(",", "\n", "،")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .map { name ->
                VoicePersona(
                    id = "custom_srv:$name",
                    nameAr = name,
                    subtitleAr = "خادم صوتي مخصّص",
                    dialect = null,
                    engineSource = VoiceEngineSource.CUSTOM_SERVER,
                    engineVoiceId = name,
                    localeTag = "ar",
                    sampleText = "أهلاً بك، هذه تجربة حقيقية من خادمك الصوتي المخصّص بصوت $name."
                )
            }
    }
}

data class VoiceSample(
    val id: String = UUID.randomUUID().toString().replace("-", "").take(12),
    val name: String,
    val filePath: String,
    val extension: String = "ogg",
    val mimeType: String = "audio/ogg",
    val durationSec: Int = 0,
    val source: String = "device", // "telegram" or "device"
    val clonedVoiceId: String = "",
    val clonedEngine: String = "", // "elevenlabs" or "custom_server"
    val createdAtMs: Long = System.currentTimeMillis()
)

