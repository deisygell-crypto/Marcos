package com.example.arabvoice.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val TAG = "GeminiTtsRepo"
private const val PRIMARY_TTS_MODEL = "gemini-3.8-flash-tts"
private const val FALLBACK_TTS_MODEL = "gemini-3.8-flash-lite-tts"
private const val PRIMARY_TIMEOUT_MS = 35_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private val SAMPLE_RATE_REGEX = Regex("rate=(\\d+)")
private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")

data class SynthesizedAudio(
    val bytes: ByteArray,
    val mimeType: String,
    val fileExtension: String,
    val engineUsed: String
)

/**
 * Generates studio-grade human Arabic speech via Firebase AI Logic using
 * `gemini-3.8-flash-tts` (with automatic failover to `gemini-3.8-flash-lite-tts`).
 *
 * Uses `SpeechConfig(Voice(name))` WITHOUT forcing `languageCode` (which caused
 * HTTP 400 / wrong-accent fallbacks on regional Arabic variants) and steers the
 * exact country accent, speaker age/persona, breathing, and emotion via director notes.
 */
class GeminiTtsRepository {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || "403" in msg || "401" in msg) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                "unavailable" in msg || "overloaded" in msg ||
                "high demand" in msg || "quota" in msg || "rate limit" in msg
        }
        return false
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun callModel(
        modelName: String,
        voiceName: String,
        prompt: String,
        timeoutMs: Long
    ): SynthesizedAudio {
        val model = Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                // TTS models only accept AUDIO modality and SpeechConfig (no temperature/topP/systemInstruction).
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voiceName))
            }
        )

        val response = withTimeout(timeoutMs) {
            model.generateContent(prompt)
        }

        val audioPart = response.inlineDataParts.firstOrNull {
            it.mimeType.startsWith("audio/", ignoreCase = true)
        } ?: response.inlineDataParts.firstOrNull()

        if (audioPart == null || audioPart.inlineData.isEmpty()) {
            throw IllegalStateException("لم يُرجع محرك $modelName بيانات صوتية. حاول بنص أقصر أو بصوت آخر.")
        }

        val rawBytes = audioPart.inlineData
        val mime = audioPart.mimeType.lowercase()

        return when {
            mime.contains("mpeg") || mime.contains("mp3") -> SynthesizedAudio(
                bytes = rawBytes,
                mimeType = "audio/mpeg",
                fileExtension = "mp3",
                engineUsed = modelName
            )
            mime.contains("wav") || isRiffWave(rawBytes) -> SynthesizedAudio(
                bytes = rawBytes,
                mimeType = "audio/wav",
                fileExtension = "wav",
                engineUsed = modelName
            )
            else -> {
                val sampleRate = SAMPLE_RATE_REGEX.find(mime)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24_000
                val polishedPcm = polishPcm16Mono(rawBytes, sampleRate)
                SynthesizedAudio(
                    bytes = wrapPcm16MonoAsWav(polishedPcm, sampleRate),
                    mimeType = "audio/wav",
                    fileExtension = "wav",
                    engineUsed = modelName
                )
            }
        }
    }

    suspend fun synthesizeStudioSpeech(
        text: String,
        speaker: VoiceSpeaker,
        dialect: ArabDialect,
        category: VoiceCategory,
        tone: ToneStyle
    ): SynthesizedAudio {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            throw IllegalArgumentException("اكتب النص أولاً قبل توليد الصوت")
        }

        val personaDirection = when (category) {
            VoiceCategory.WOMAN -> "A real native Arab woman speaking spontaneously like a real voice note or podcast host."
            VoiceCategory.MAN -> "A real native Arab man speaking spontaneously like a real voice note or podcast host."
            VoiceCategory.BOY -> "A real young boy around 8 years old speaking playfully, innocently, and naturally with genuine child voice warmth."
            VoiceCategory.GIRL -> "A real young girl around 8 years old speaking sweetly, brightly, and naturally with genuine child voice warmth."
        }

        val prompt = buildString {
            appendLine("Read the Arabic text below out loud in ${dialect.directorAccentEn}.")
            appendLine("Speaker persona: $personaDirection")
            appendLine("Delivery style: ${tone.directorDirectionEn}")
            appendLine("Sound 100% like an authentic human voice recording with natural micro-pauses, breathing, subtle warmth, and real colloquial pronunciation. Avoid flat, robotic, stiff, or news-anchor delivery.")
            appendLine("Speak ONLY the Arabic text after the colon and do not read these instructions:")
            append(cleanText)
        }

        return try {
            callModel(
                modelName = PRIMARY_TTS_MODEL,
                voiceName = speaker.backendVoiceId,
                prompt = prompt,
                timeoutMs = PRIMARY_TIMEOUT_MS
            )
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "$PRIMARY_TTS_MODEL timed out; falling back to $FALLBACK_TTS_MODEL", e)
            callModel(
                modelName = FALLBACK_TTS_MODEL,
                voiceName = speaker.backendVoiceId,
                prompt = prompt,
                timeoutMs = FALLBACK_TIMEOUT_MS
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                Log.e(TAG, "Gemini TTS error ($PRIMARY_TTS_MODEL): ${e.message}", e)
                throw e
            }
            Log.w(TAG, "$PRIMARY_TTS_MODEL transient error; falling back to $FALLBACK_TTS_MODEL", e)
            callModel(
                modelName = FALLBACK_TTS_MODEL,
                voiceName = speaker.backendVoiceId,
                prompt = prompt,
                timeoutMs = FALLBACK_TIMEOUT_MS
            )
        }
    }

    private fun isRiffWave(bytes: ByteArray): Boolean {
        return bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
    }

    private fun polishPcm16Mono(pcmBytes: ByteArray, sampleRate: Int): ByteArray {
        val sampleCount = pcmBytes.size / 2
        if (sampleCount < sampleRate / 10) return pcmBytes

        val buffer = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        val samples = ShortArray(sampleCount)
        var maxPeak = 1
        for (i in 0 until sampleCount) {
            val s = buffer.short
            samples[i] = s
            val a = abs(s.toInt())
            if (a > maxPeak) maxPeak = a
        }

        val silenceThreshold = max(180, (maxPeak * 0.015).roundToInt())
        val padSamples = (sampleRate * 0.045).roundToInt()

        var start = 0
        while (start < sampleCount && abs(samples[start].toInt()) < silenceThreshold) {
            start++
        }
        var end = sampleCount - 1
        while (end > start && abs(samples[end].toInt()) < silenceThreshold) {
            end--
        }

        start = max(0, start - padSamples)
        end = min(sampleCount - 1, end + padSamples)
        val trimmedLen = (end - start + 1).coerceAtLeast(sampleCount.coerceAtMost(1))

        val targetPeak = 28_500.0
        val gain = if (maxPeak in 500..24_000) (targetPeak / maxPeak).coerceAtMost(2.5) else 1.0
        val fadeSamples = min((sampleRate * 0.012).roundToInt(), trimmedLen / 4)

        val out = ByteBuffer.allocate(trimmedLen * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until trimmedLen) {
            val fadeIn = if (i < fadeSamples && fadeSamples > 0) i.toDouble() / fadeSamples else 1.0
            val fadeOut = if (i >= trimmedLen - fadeSamples && fadeSamples > 0) {
                (trimmedLen - 1 - i).toDouble() / fadeSamples
            } else 1.0
            val envelope = min(fadeIn, fadeOut)
            val scaled = (samples[start + i] * gain * envelope)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            out.putShort(scaled)
        }
        return out.array()
    }

    private fun wrapPcm16MonoAsWav(pcmData: ByteArray, sampleRate: Int): ByteArray {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val out = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        out.write(header.array())
        out.write(pcmData)
        return out.toByteArray()
    }
}
