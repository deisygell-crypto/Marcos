package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.isFirebaseReady
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ofuq_settings")

enum class AiProvider(
    val labelAr: String,
    val shortBadge: String,
    val requiresKey: Boolean,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val keyHintAr: String,
    val presetModels: List<String>
) {
    POLLINATIONS(
        labelAr = "مفتوح مجاني (بدون مفتاح)",
        shortBadge = "Open Free",
        requiresKey = false,
        defaultBaseUrl = "https://text.pollinations.ai/openai",
        defaultModel = "openai",
        keyHintAr = "لا يحتاج أي مفتاح API — تحويل تلقائي بين عدة نماذج مجانية",
        presetModels = listOf(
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
    ),
    GEMINI_FIREBASE(
        labelAr = "Gemini (Firebase المباشر)",
        shortBadge = "Gemini Live",
        requiresKey = false,
        defaultBaseUrl = "",
        defaultModel = "gemini-4-hydrogen",
        keyHintAr = "يعمل عند توفر google-services.json دون مفتاح API",
        presetModels = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite")
    ),
    OPENROUTER(
        labelAr = "OpenRouter (مفتوح المصدر)",
        shortBadge = "OpenRouter",
        requiresKey = true,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "openrouter/free",
        keyHintAr = "أدخل مفتاح OpenRouter المجاني من openrouter.ai",
        presetModels = listOf(
            "openrouter/free",
            "google/gemma-4-31b-it:free",
            "google/gemma-4-26b-a4b-it:free",
            "nvidia/nemotron-3-ultra-550b-a55b:free",
            "nvidia/nemotron-3.5-lightning:free"
        )
    ),
    GROQ(
        labelAr = "Groq LPU (سرعة فائقة)",
        shortBadge = "Groq",
        requiresKey = true,
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        keyHintAr = "أدخل مفتاح Groq المجاني من console.groq.com",
        presetModels = listOf(
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "qwen/qwen3-32b",
            "openai/gpt-oss-120b",
            "openai/gpt-oss-20b"
        )
    ),
    CUSTOM(
        labelAr = "خادم محلي / مخصص (Ollama)",
        shortBadge = "Ollama / Custom",
        requiresKey = false,
        defaultBaseUrl = "http://10.0.2.2:11434/v1",
        defaultModel = "llama3.2",
        keyHintAr = "مفتاح API اختياري لخوادم vLLM / LM Studio / Ollama",
        presetModels = listOf("llama3.2", "qwen2.5-coder", "deepseek-r1", "gemma3")
    )
}

enum class ImageEngine(val labelAr: String) {
    POLLINATIONS("مفتوح مجاني (Pollinations)"),
    GEMINI_NANO("Gemini Nano Banana 2.1")
}

enum class ModelDepth(val labelAr: String, val descAr: String) {
    FAST("سريع", "استجابة فورية بأقل زمن انتظار"),
    BALANCED("متوازن", "توازن مثالي بين الذكاء والسرعة"),
    DEEP("عميق", "تحليل وبرمجة متقدمة")
}

data class PersonaPreset(
    val id: String,
    val titleAr: String,
    val instruction: String
)

val DEFAULT_PERSONA_PRESETS = listOf(
    PersonaPreset(
        id = "general",
        titleAr = "شامل ومباشر",
        instruction = "أنت أفق AI، مساعد ذكاء اصطناعي متكامل ومباشر وعملي. أجب باللغة التي يستخدمها المستخدم (العربية افتراضياً) بوضوح وعمق ومنهجية احترافية. قدم حلولاً حقيقية وعملية وكاملة دون اختصارات أو حشو."
    ),
    PersonaPreset(
        id = "architect",
        titleAr = "مهندس برمجيات",
        instruction = "أنت مهندس برمجيات أول ومصمم معمارية تطبيقات (Android, Web, Backend, Python, AI). اكتب كوداً حقيقياً ونظيفاً وقابلاً للتشغيل مباشرة مع شرح البنية والخطوات العملية بدون كود وهمي."
    ),
    PersonaPreset(
        id = "writer",
        titleAr = "كاتب ومبدع",
        instruction = "أنت كاتب ومحرر إبداعي محترف. صغ المحتوى والقصص والمقالات والسيناريوهات بأسلوب أدبي رفيع وأفكار مبتكرة وتنظيم جذاب يتناسب تماماً مع هدف المستخدم."
    ),
    PersonaPreset(
        id = "analyst",
        titleAr = "محلل وباحث",
        instruction = "أنت محلل استراتيجي وباحث دقيق. فكك المشكلات المعقدة إلى نقاط منظمة، اعرض المقارنات والإيجابيات والسلبيات بوضوح، وميّز دائماً بين الحقائق المؤكدة والتقديرات."
    ),
    PersonaPreset(
        id = "translator",
        titleAr = "مترجم احترافي",
        instruction = "أنت مترجم محترف متعدد اللغات. ترجم النصوص بدقة مع الحفاظ على السياق والنبرة والمعنى الطبيعي بدلاً من الترجمة الحرفية."
    )
)

data class UserSettings(
    val systemInstruction: String = DEFAULT_PERSONA_PRESETS.first().instruction,
    val selectedPresetId: String = DEFAULT_PERSONA_PRESETS.first().id,
    val modelDepth: ModelDepth = ModelDepth.BALANCED,
    val temperature: Float = 0.8f,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val provider: AiProvider = if (isFirebaseReady) AiProvider.GEMINI_FIREBASE else AiProvider.POLLINATIONS,
    val imageEngine: ImageEngine = if (isFirebaseReady) ImageEngine.GEMINI_NANO else ImageEngine.POLLINATIONS,
    val openRouterKey: String = "",
    val groqKey: String = "",
    val customApiKey: String = "",
    val customBaseUrl: String = AiProvider.CUSTOM.defaultBaseUrl,
    val openRouterModel: String = AiProvider.OPENROUTER.defaultModel,
    val groqModel: String = AiProvider.GROQ.defaultModel,
    val pollinationsModel: String = AiProvider.POLLINATIONS.defaultModel,
    val customModel: String = AiProvider.CUSTOM.defaultModel,
    val pollinationsImageModel: String = "flux",
    val enhanceImagePrompt: Boolean = true
) {
    fun apiKeyFor(target: AiProvider): String = when (target) {
        AiProvider.OPENROUTER -> openRouterKey
        AiProvider.GROQ -> groqKey
        AiProvider.CUSTOM -> customApiKey
        else -> ""
    }

    fun modelIdFor(target: AiProvider): String = when (target) {
        AiProvider.POLLINATIONS -> pollinationsModel
        AiProvider.OPENROUTER -> openRouterModel
        AiProvider.GROQ -> groqModel
        AiProvider.CUSTOM -> customModel
        AiProvider.GEMINI_FIREBASE -> if (modelDepth == ModelDepth.FAST) "gemini-3.5-flash-lite" else "gemini-4-hydrogen"
    }
}

class UserSettingsRepository(private val context: Context) {
    private object Keys {
        val SYSTEM_INSTRUCTION = stringPreferencesKey("system_instruction")
        val PRESET_ID = stringPreferencesKey("preset_id")
        val MODEL_DEPTH = stringPreferencesKey("model_depth")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PROVIDER = stringPreferencesKey("ai_provider")
        val IMAGE_ENGINE = stringPreferencesKey("image_engine")
        val OPENROUTER_KEY = stringPreferencesKey("openrouter_key")
        val GROQ_KEY = stringPreferencesKey("groq_key")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        val CUSTOM_BASE_URL = stringPreferencesKey("custom_base_url")
        val OPENROUTER_MODEL = stringPreferencesKey("openrouter_model")
        val GROQ_MODEL = stringPreferencesKey("groq_model")
        val POLLINATIONS_MODEL = stringPreferencesKey("pollinations_model")
        val CUSTOM_MODEL = stringPreferencesKey("custom_model")
        val POLLINATIONS_IMAGE_MODEL = stringPreferencesKey("pollinations_image_model")
        val ENHANCE_IMAGE_PROMPT = stringPreferencesKey("enhance_image_prompt")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val defaultProvider = if (isFirebaseReady) AiProvider.GEMINI_FIREBASE else AiProvider.POLLINATIONS
        val defaultImgEngine = if (isFirebaseReady) ImageEngine.GEMINI_NANO else ImageEngine.POLLINATIONS
        val providerName = prefs[Keys.PROVIDER]
        val imgEngineName = prefs[Keys.IMAGE_ENGINE]
        val depthName = prefs[Keys.MODEL_DEPTH] ?: ModelDepth.BALANCED.name
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name

        val resolvedProvider = providerName?.let {
            runCatching { AiProvider.valueOf(it) }.getOrNull()
        } ?: defaultProvider

        val effectiveProvider = if (resolvedProvider == AiProvider.GEMINI_FIREBASE && !isFirebaseReady) {
            AiProvider.POLLINATIONS
        } else {
            resolvedProvider
        }

        val resolvedImgEngine = imgEngineName?.let {
            runCatching { ImageEngine.valueOf(it) }.getOrNull()
        } ?: defaultImgEngine

        val effectiveImgEngine = if (resolvedImgEngine == ImageEngine.GEMINI_NANO && !isFirebaseReady) {
            ImageEngine.POLLINATIONS
        } else {
            resolvedImgEngine
        }

        UserSettings(
            systemInstruction = prefs[Keys.SYSTEM_INSTRUCTION]
                ?: DEFAULT_PERSONA_PRESETS.first().instruction,
            selectedPresetId = prefs[Keys.PRESET_ID] ?: DEFAULT_PERSONA_PRESETS.first().id,
            modelDepth = runCatching { ModelDepth.valueOf(depthName) }.getOrDefault(ModelDepth.BALANCED),
            temperature = (prefs[Keys.TEMPERATURE] ?: 0.8f).coerceIn(0f, 2f),
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK),
            provider = effectiveProvider,
            imageEngine = effectiveImgEngine,
            openRouterKey = prefs[Keys.OPENROUTER_KEY].orEmpty(),
            groqKey = prefs[Keys.GROQ_KEY].orEmpty(),
            customApiKey = prefs[Keys.CUSTOM_API_KEY].orEmpty(),
            customBaseUrl = prefs[Keys.CUSTOM_BASE_URL] ?: AiProvider.CUSTOM.defaultBaseUrl,
            openRouterModel = prefs[Keys.OPENROUTER_MODEL] ?: AiProvider.OPENROUTER.defaultModel,
            groqModel = prefs[Keys.GROQ_MODEL] ?: AiProvider.GROQ.defaultModel,
            pollinationsModel = prefs[Keys.POLLINATIONS_MODEL] ?: AiProvider.POLLINATIONS.defaultModel,
            customModel = prefs[Keys.CUSTOM_MODEL] ?: AiProvider.CUSTOM.defaultModel,
            pollinationsImageModel = prefs[Keys.POLLINATIONS_IMAGE_MODEL] ?: "flux",
            enhanceImagePrompt = (prefs[Keys.ENHANCE_IMAGE_PROMPT] ?: "true") == "true"
        )
    }

    suspend fun updateSystemInstruction(instruction: String, presetId: String = "custom") {
        context.dataStore.edit { prefs ->
            prefs[Keys.SYSTEM_INSTRUCTION] = instruction
            prefs[Keys.PRESET_ID] = presetId
        }
    }

    suspend fun updateModelDepth(depth: ModelDepth) {
        context.dataStore.edit { prefs -> prefs[Keys.MODEL_DEPTH] = depth.name }
    }

    suspend fun updateTemperature(temperature: Float) {
        context.dataStore.edit { prefs -> prefs[Keys.TEMPERATURE] = temperature.coerceIn(0f, 2f) }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateProvider(provider: AiProvider) {
        context.dataStore.edit { prefs -> prefs[Keys.PROVIDER] = provider.name }
    }

    suspend fun updateImageEngine(engine: ImageEngine) {
        context.dataStore.edit { prefs -> prefs[Keys.IMAGE_ENGINE] = engine.name }
    }

    suspend fun updateApiKey(provider: AiProvider, key: String) {
        context.dataStore.edit { prefs ->
            when (provider) {
                AiProvider.OPENROUTER -> prefs[Keys.OPENROUTER_KEY] = key.trim()
                AiProvider.GROQ -> prefs[Keys.GROQ_KEY] = key.trim()
                AiProvider.CUSTOM -> prefs[Keys.CUSTOM_API_KEY] = key.trim()
                else -> Unit
            }
        }
    }

    suspend fun updateModelId(provider: AiProvider, modelId: String) {
        context.dataStore.edit { prefs ->
            when (provider) {
                AiProvider.POLLINATIONS -> prefs[Keys.POLLINATIONS_MODEL] = modelId.trim()
                AiProvider.OPENROUTER -> prefs[Keys.OPENROUTER_MODEL] = modelId.trim()
                AiProvider.GROQ -> prefs[Keys.GROQ_MODEL] = modelId.trim()
                AiProvider.CUSTOM -> prefs[Keys.CUSTOM_MODEL] = modelId.trim()
                else -> Unit
            }
        }
    }

    suspend fun updateCustomBaseUrl(url: String) {
        context.dataStore.edit { prefs -> prefs[Keys.CUSTOM_BASE_URL] = url.trim() }
    }

    suspend fun updatePollinationsImageModel(modelId: String) {
        context.dataStore.edit { prefs -> prefs[Keys.POLLINATIONS_IMAGE_MODEL] = modelId.trim() }
    }

    suspend fun updateEnhanceImagePrompt(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.ENHANCE_IMAGE_PROMPT] = enabled.toString() }
    }
}
