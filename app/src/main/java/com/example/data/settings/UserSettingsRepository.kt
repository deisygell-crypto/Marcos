package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ofuq_settings")

enum class ModelDepth(val labelAr: String, val descAr: String) {
    FAST("سريع", "استجابة فورية عبر gemini-3.5-flash-lite"),
    BALANCED("متوازن", "ذكاء عالٍ وسرعة عبر gemini-4-hydrogen"),
    DEEP("عميق", "تحليل وبرمجة متقدمة عبر gemini-4-hydrogen")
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
        instruction = "أنت أفق AI، مساعد ذكاء اصطناعي متكامل ومباشر وعملي. أجب باللغة التي يستخدمها المستخدم (العربية افتراضياً) بوضوح وعمق ومنهجية احترافية. قدم حلولاً حقيقية وعملية وكاملة دون اختصارات أو حشو، وكن صريحاً تماماً بشأن قدراتك الحقيقية."
    ),
    PersonaPreset(
        id = "architect",
        titleAr = "مهندس برمجيات",
        instruction = "أنت مهندس برمجيات أول ومصمم معمارية تطبيقات (Android, Web, Backend, Python, AI). عند طلب كود أو تطبيق، اكتب كوداً حقيقياً ونظيفاً وقابلاً للتشغيل مباشرة مع شرح البنية والخطوات العملية دون كود وهمي أو placeholders."
    ),
    PersonaPreset(
        id = "writer",
        titleAr = "كاتب ومبدع",
        instruction = "أنت كاتب ومحرر إبداعي محترف. صغ المحتوى والقصص والمقالات والسيناريوهات بأسلوب أدبي رفيع وأفكار مبتكرة وتنظيم جذاب يتناسب تماماً مع هدف المستخدم وجمهوره."
    ),
    PersonaPreset(
        id = "analyst",
        titleAr = "محلل وباحث",
        instruction = "أنت محلل استراتيجي وباحث دقيق. فكك المشكلات المعقدة إلى نقاط منظمة، اعرض المقارنات والإيجابيات والسلبيات بوضوح، وميّز دائماً بين الحقائق المؤكدة والتقديرات."
    ),
    PersonaPreset(
        id = "translator",
        titleAr = "مترجم احترافي",
        instruction = "أنت مترجم محترف متعدد اللغات. ترجم النصوص بدقة مع الحفاظ على السياق والنبرة والمعنى الطبيعي بدلاً من الترجمة الحرفية، وقدم ملاحظات ثقافية أو لغوية عند الحاجة."
    )
)

data class UserSettings(
    val systemInstruction: String = DEFAULT_PERSONA_PRESETS.first().instruction,
    val selectedPresetId: String = DEFAULT_PERSONA_PRESETS.first().id,
    val modelDepth: ModelDepth = ModelDepth.BALANCED,
    val temperature: Float = 0.8f,
    val themeMode: ThemeMode = ThemeMode.DARK
)

class UserSettingsRepository(private val context: Context) {
    private object Keys {
        val SYSTEM_INSTRUCTION = stringPreferencesKey("system_instruction")
        val PRESET_ID = stringPreferencesKey("preset_id")
        val MODEL_DEPTH = stringPreferencesKey("model_depth")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val depthName = prefs[Keys.MODEL_DEPTH] ?: ModelDepth.BALANCED.name
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        UserSettings(
            systemInstruction = prefs[Keys.SYSTEM_INSTRUCTION]
                ?: DEFAULT_PERSONA_PRESETS.first().instruction,
            selectedPresetId = prefs[Keys.PRESET_ID] ?: DEFAULT_PERSONA_PRESETS.first().id,
            modelDepth = runCatching { ModelDepth.valueOf(depthName) }.getOrDefault(ModelDepth.BALANCED),
            temperature = (prefs[Keys.TEMPERATURE] ?: 0.8f).coerceIn(0f, 2f),
            themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.DARK)
        )
    }

    suspend fun updateSystemInstruction(instruction: String, presetId: String = "custom") {
        context.dataStore.edit { prefs ->
            prefs[Keys.SYSTEM_INSTRUCTION] = instruction
            prefs[Keys.PRESET_ID] = presetId
        }
    }

    suspend fun updateModelDepth(depth: ModelDepth) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MODEL_DEPTH] = depth.name
        }
    }

    suspend fun updateTemperature(temperature: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TEMPERATURE] = temperature.coerceIn(0f, 2f)
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }
}
