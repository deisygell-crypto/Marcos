package com.example.arabvoice.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "DialectRewriter"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class RewriteResult(
    val text: String,
    val usedFallback: Boolean
)

class DialectRewriterRepository {

    private val sharedSystemInstruction = content {
        text(
            "أنت مخرج لغوي وصوتي عربي محترف، متخصص في تحويل أي نص عربي (سواء كان بالفصحى أو بأي لهجة عربية أخرى) إلى نص منطوق واقعي وطبيعي جداً جاهز للقراءة بمحرك صوت عصبي.\n" +
                "القواعد الإلزامية:\n" +
                "1) حوّل المفردات وترتيب الكلام ليطابق اللهجة المطلوبة بدقة وواقعية، حتى لو كان النص الأصلي بالفصحى أو بلهجة دولة أخرى.\n" +
                "2) طابق الأسلوب المطلوب (عادي / ودود / حماسي / هادئ / رسمي) ونوع المتحدث (بنت / رجل / طفل / طفلة).\n" +
                "3) نظّم علامات الترقيم بنعومة واقعية تشبه التنفس البشري الطبيعي: فاصلة عربية (،) للوقف القصير، ونقطة في نهاية الجملة، وعلامة استفهام (؟) وتعجب (!) في مواضعها فقط، وتجنب الإكثار من النقاط (...) حتى لا يتقطع الصوت بشكل آلي.\n" +
                "4) لا تضع تشكيلاً كاملاً أبداً لأن ذلك يجعل النطق متقطعاً وآلياً؛ ضع حركة واحدة فقط على الكلمة الغامضة فعلاً إن لزم.\n" +
                "5) حافظ على كامل المعنى الأصلي والأرقام والأسماء، ولا تحذف فكرة مهمة.\n" +
                "6) أرجع النص النهائي المنطوق فقط! بدون أي شرح، بدون مقدمات، بدون أقواس اقتباس، بدون نجوم Markdown أو إيموجي."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun rewriteToDialectStream(
        inputText: String,
        dialect: ArabDialect,
        category: VoiceCategory,
        tone: ToneStyle,
        onChunk: (accumulatedText: String) -> Unit
    ): RewriteResult {
        val personaHint = when (category) {
            VoiceCategory.WOMAN -> "امرأة / بنت (استخدم صيغة المؤنث للمتحدثة مثل: عايزة/أبغى/حابة/بدّي)"
            VoiceCategory.MAN -> "رجل / شاب (استخدم صيغة المذكر للمتحدث)"
            VoiceCategory.BOY -> "طفل ولد (جمل قصيرة بسيطة، عفوية وبريئة بصيغة المذكر)"
            VoiceCategory.GIRL -> "طفلة بنت (جمل قصيرة بسيطة، عفوية وبريئة بصيغة المؤنث)"
        }

        val prompt = buildString {
            appendLine("اللهجة الهدف المطلوبة: ${dialect.aiHintEn}")
            appendLine("قاموس التحويل المقترح لهذه اللهجة: ${dialect.vocabRulesAr}")
            appendLine("الأسلوب المطلوب: ${tone.labelAr} (${tone.aiToneEn})")
            appendLine("قاعدة الأسلوب: ${tone.aiStyleRuleAr}")
            appendLine("المتحدث: $personaHint")
            appendLine("حوّل ورتّب النص التالي (سواء كان فصحى أو لهجة أخرى) ليكون طبيعياً 100% عند نطقه بهذه اللهجة وهذا الأسلوب:")
            append(inputText.trim())
        }

        suspend fun streamWithModel(model: GenerativeModel): String {
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(cleanOutput(accumulated.toString()))
                }
            }
            return cleanOutput(accumulated.toString())
        }

        var usedFallback = false
        val resultText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) { streamWithModel(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
            usedFallback = true
            withTimeout(FALLBACK_TIMEOUT_MS) { streamWithModel(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
            usedFallback = true
            withTimeout(FALLBACK_TIMEOUT_MS) { streamWithModel(fallbackModel) }
        }

        if (resultText.isBlank()) {
            throw IllegalStateException("لم يُرجع نموذج الذكاء الاصطناعي نصاً. حاول مرة أخرى.")
        }

        return RewriteResult(text = resultText, usedFallback = usedFallback)
    }

    private fun cleanOutput(raw: String): String {
        return raw
            .replace("```", "")
            .replace("**", "")
            .trim()
            .removeSurrounding("\"")
            .removeSurrounding("«", "»")
            .trim()
    }
}
