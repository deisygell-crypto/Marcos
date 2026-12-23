package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.isFirebaseReady
import com.example.data.settings.AiProvider
import com.example.data.settings.ImageEngine
import com.example.data.settings.ModelDepth
import com.example.data.settings.UserSettings
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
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

private const val TAG = "OfuqAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private const val MODEL_PRIMARY = "gemini-4-hydrogen"
private const val MODEL_FALLBACK = "gemini-3.5-flash-lite"
private const val MODEL_IMAGE = "gemini-nano-banana-2.1"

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

enum class ImageAspectOption(val labelAr: String, val ratioKey: String, val aspectRatio: AspectRatio) {
    SQUARE("1:1 مربع", "1:1", AspectRatio.SQUARE_1x1),
    LANDSCAPE("16:9 عرضي", "16:9", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT("9:16 طولي", "9:16", AspectRatio.PORTRAIT_9x16),
    CLASSIC_H("4:3 كلاسيكي", "4:3", AspectRatio.LANDSCAPE_4x3),
    CLASSIC_V("3:4 بورتريه", "3:4", AspectRatio.PORTRAIT_3x4)
}

class OfuqAiRepository(
    private val openSourceClient: OpenSourceAiClient = OpenSourceAiClient()
) {
    suspend fun getLiveFreeTextModels(forceRefresh: Boolean = false): List<String> =
        openSourceClient.fetchLivePollinationsTextModels(forceRefresh)

    suspend fun getLiveFreeImageModels(forceRefresh: Boolean = false): List<String> =
        openSourceClient.fetchLivePollinationsImageModels(forceRefresh)

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        temperature: Float,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            this.temperature = temperature
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = if (systemInstructionText.isNotBlank()) {
            content { text(systemInstructionText) }
        } else {
            null
        }
    )

    private fun buildImageModel(aspectRatio: AspectRatio): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = MODEL_IMAGE,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectRatio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    private suspend fun <T> runGeminiWithFallback(
        settings: UserSettings,
        overrideInstruction: String? = null,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        if (!isFirebaseReady) {
            throw IllegalStateException("Firebase غير مُعدّ في هذه النسخة. تعمل النماذج المجانية المفتوحة تلقائياً.")
        }

        val instruction = overrideInstruction ?: settings.systemInstruction

        if (settings.modelDepth == ModelDepth.FAST) {
            val fastModel = buildTextModel(
                modelName = MODEL_FALLBACK,
                level = ThinkingLevel.MINIMAL,
                temperature = settings.temperature,
                systemInstructionText = instruction
            )
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fastModel, MODEL_FALLBACK) }
        }

        val primaryLevel = if (settings.modelDepth == ModelDepth.DEEP) {
            ThinkingLevel.MEDIUM
        } else {
            ThinkingLevel.LOW
        }
        val primaryModel = buildTextModel(
            modelName = MODEL_PRIMARY,
            level = primaryLevel,
            temperature = settings.temperature,
            systemInstructionText = instruction
        )
        val fallbackModel = buildTextModel(
            modelName = MODEL_FALLBACK,
            level = ThinkingLevel.MINIMAL,
            temperature = settings.temperature,
            systemInstructionText = instruction
        )

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, MODEL_PRIMARY) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini hit transient error; falling back to $MODEL_FALLBACK", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, MODEL_FALLBACK) }
    }

    suspend fun streamChatTurn(
        settings: UserSettings,
        historyPairs: List<Pair<String, String>>,
        userPrompt: String,
        attachedImage: Bitmap?,
        onModelUsed: (String) -> Unit = {},
        onDelta: (String) -> Unit
    ): String {
        val activeProvider = if (settings.provider == AiProvider.GEMINI_FIREBASE && !isFirebaseReady) {
            AiProvider.POLLINATIONS
        } else {
            settings.provider
        }

        return if (activeProvider == AiProvider.GEMINI_FIREBASE) {
            val historyContents: List<Content> = historyPairs.map { (role, text) ->
                val geminiRole = if (role == "user") "user" else "model"
                content(geminiRole) { text(text) }
            }
            val turnContent = content("user") {
                if (attachedImage != null) image(attachedImage)
                text(userPrompt)
            }
            runGeminiWithFallback(settings = settings) { model, usedModel ->
                onModelUsed(usedModel)
                val chat = model.startChat(history = historyContents)
                val buffer = StringBuilder()
                chat.sendMessageStream(turnContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onDelta(buffer.toString())
                    }
                }
                buffer.toString()
            }
        } else {
            openSourceClient.streamChatCompletion(
                provider = activeProvider,
                settings = settings,
                systemInstruction = settings.systemInstruction,
                historyPairs = historyPairs,
                userPrompt = userPrompt,
                attachedImage = attachedImage,
                onModelUsed = onModelUsed,
                onDelta = onDelta
            )
        }
    }

    suspend fun streamCodeGeneration(
        settings: UserSettings,
        language: String,
        action: String,
        prompt: String,
        onModelUsed: (String) -> Unit = {},
        onDelta: (String) -> Unit
    ): String {
        val codeInstruction = buildString {
            append("أنت مهندس برمجيات خبير. ")
            append("المهمة المطلوبة: $action. ")
            append("اللغة/التقنية المستهدفة: $language. ")
            append("اكتب كوداً حقيقياً ونظيفاً وكاملاً وجاهزاً للتشغيل داخل بلوك Markdown (```$language ... ```) بدون أجزاء وهمية أو اختصارات. ")
            if (language.contains("HTML", ignoreCase = true) || language.contains("Web", ignoreCase = true)) {
                append("إذا طلب المستخدم تطبيق ويب أو واجهة، اجمع HTML وCSS وJavaScript داخل ملف HTML واحد متكامل داخل ```html ... ``` ليعمل مباشرة في المعاينة الحية. ")
            }
            append("أضف بعد الكود شرحاً موجزاً باللغة العربية لطريقة التشغيل وأهم النقاط.")
        }

        val activeProvider = if (settings.provider == AiProvider.GEMINI_FIREBASE && !isFirebaseReady) {
            AiProvider.POLLINATIONS
        } else {
            settings.provider
        }

        return if (activeProvider == AiProvider.GEMINI_FIREBASE) {
            runGeminiWithFallback(
                settings = settings,
                overrideInstruction = codeInstruction
            ) { model, usedModel ->
                onModelUsed(usedModel)
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onDelta(buffer.toString())
                    }
                }
                buffer.toString()
            }
        } else {
            openSourceClient.streamChatCompletion(
                provider = activeProvider,
                settings = settings,
                systemInstruction = codeInstruction,
                historyPairs = emptyList(),
                userPrompt = prompt,
                attachedImage = null,
                onModelUsed = onModelUsed,
                onDelta = onDelta
            )
        }
    }

    suspend fun generateImage(
        prompt: String,
        aspectOption: ImageAspectOption,
        engine: ImageEngine,
        preferredModel: String = "flux",
        enhancePrompt: Boolean = true,
        negativePrompt: String = "",
        forcedSeed: Int? = null
    ): ImageGenerationResult {
        val useGemini = engine == ImageEngine.GEMINI_NANO && isFirebaseReady
        if (!useGemini) {
            return openSourceClient.generatePollinationsImage(
                prompt = prompt,
                aspectOption = aspectOption,
                preferredModel = preferredModel,
                enhancePrompt = enhancePrompt,
                negativePrompt = negativePrompt,
                forcedSeed = forcedSeed
            )
        }
        val model = buildImageModel(aspectOption.aspectRatio)
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(prompt)
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
        return if (bitmap != null) {
            ImageGenerationResult(bitmap = bitmap, modelUsed = MODEL_IMAGE, seed = 0)
        } else {
            throw IllegalStateException(
                "لم يُرجع Nano Banana صورة. جرّب محرك (مفتوح مجاني - Pollinations) أو تحقق من خطة Blaze."
            )
        }
    }

    suspend fun editImage(
        sourceBitmap: Bitmap,
        editInstruction: String,
        aspectOption: ImageAspectOption,
        engine: ImageEngine
    ): ImageGenerationResult {
        if (engine != ImageEngine.GEMINI_NANO || !isFirebaseReady) {
            throw IllegalStateException(
                "تعديل الصور الموجودة (Image-to-Image) يتطلب محرك Gemini Nano Banana مع إعداد Firebase. يمكنك توليد صور جديدة مجاناً الآن عبر Pollinations."
            )
        }
        val model = buildImageModel(aspectOption.aspectRatio)
        val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
            val response = model.generateContent(
                content {
                    image(sourceBitmap)
                    text(editInstruction)
                }
            )
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
        return if (bitmap != null) {
            ImageGenerationResult(bitmap = bitmap, modelUsed = MODEL_IMAGE, seed = 0)
        } else {
            throw IllegalStateException(
                "لم يُرجع النموذج صورة معدّلة. جرّب وصف التعديل بشكل أوضح."
            )
        }
    }
}
