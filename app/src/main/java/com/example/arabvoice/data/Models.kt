package com.example.arabvoice.data

enum class ArabDialect(
    val id: String,
    val nameAr: String,
    val flag: String,
    val localePrefix: String,
    val sampleText: String,
    val aiHintEn: String,
    val vocabRulesAr: String
) {
    EGYPT(
        id = "EG",
        nameAr = "مصر",
        flag = "🇪🇬",
        localePrefix = "ar-EG",
        sampleText = "إزيك يا صاحبي؟ النهارده عندنا فكرة جامدة جداً... خلينا نسمعها سوا!",
        aiHintEn = "Egyptian Arabic (مصري قاهري طبيعي)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات مصرية يومية طبيعية مثل: أريد=عايز، الآن=دلوقتي، ماذا=إيه، لماذا=ليه، كيف=إزاي، جداً=أوي أو جداً، ليس=مِش، هذا=ده، هذه=دي، هكذا=كده، لكي/لأن=عشان، ذهب=راح، يوجد=فيه، يجب=لازم، جميل=حلو، سريعاً=بسرعة، معاً=سوا."
    ),
    IRAQ(
        id = "IQ",
        nameAr = "العراق",
        flag = "🇮🇶",
        localePrefix = "ar-IQ",
        sampleText = "هلو شلونك عيني؟ اليوم عدنا موضوع كلش حلو... اسمعه ويانا!",
        aiHintEn = "Iraqi Arabic (عراقي بغدادي طبيعي)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات عراقية طبيعية مثل: أريد=أريد أو حاب، الآن=هسه، ماذا=شنو، لماذا=ليش، كيف=شلون، جداً=كلش، ليس=مو، هذا=هذا، هذه=هاي، هكذا=هيج، لأن/لكي=علمود أو حتى، يوجد=أكو، لا يوجد=ماكو، جيد=زين، معنا=ويانا، سريعاً=بسرعة."
    ),
    SAUDI(
        id = "SA",
        nameAr = "السعودية",
        flag = "🇸🇦",
        localePrefix = "ar-SA",
        sampleText = "يا هلا وغلا، كيف حالك؟ اليوم عندنا سالفة مرة حلوة... خلنا نسمعها!",
        aiHintEn = "Saudi Arabic (سعودي طبيعي واضح ومألوف)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات سعودية طبيعية مفهومة مثل: الآن=الحين، ماذا=وش، لماذا=ليه، كيف=كيف أو وشلون، جداً=مرّة، ليس=مو، هذا=هذا، هذه=ذي أو هذي، لأن/لكي=عشان، أريد=أبي أو أبغى، يوجد=فيه، لا يوجد=ما فيه، جميل=حلو، هيا بنا=خلّنا."
    ),
    ALGERIA(
        id = "DZ",
        nameAr = "الجزائر",
        flag = "🇩🇿",
        localePrefix = "ar-DZ",
        sampleText = "واش راك خويا؟ اليوم جبنالكم فكرة هايلة بزاف... اسمعها مليح!",
        aiHintEn = "Algerian Arabic (دارجة جزائرية طبيعية ومفهومة)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات جزائرية سلسة ومفهومة مثل: الآن=درك، ماذا=واش، لماذا=علاش، كيف=كيفاش، جداً=بزاف، ليس=ماشي، هذا=هادا، هذه=هادي، أريد=حاب أو راني باغي، جيد=مليح أو هايل، يوجد=كاين، لا يوجد=ماكانش، فقط=برك، هكذا=هكا."
    ),
    MOROCCO(
        id = "MA",
        nameAr = "المغرب",
        flag = "🇲🇦",
        localePrefix = "ar-MA",
        sampleText = "السلام، كي داير؟ اليوم عندنا واحد الفكرة زوينة بزاف... سمع معايا!",
        aiHintEn = "Moroccan Arabic (دارجة مغربية واضحة ومفهومة)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات مغربية طبيعية مثل: الآن=دابا، ماذا=شنو أو آش، لماذا=علاش، كيف=كيفاش أو كي داير، جداً=بزاف، ليس=ماشي، جميل=زوين، جيد=مزيان، أريد=بغيت، يوجد=كاين، لا يوجد=ما كاينش، حسناً=واخا، كثيراً=بزاف، هكذا=هكا."
    ),
    KUWAIT(
        id = "KW",
        nameAr = "الكويت",
        flag = "🇰🇼",
        localePrefix = "ar-KW",
        sampleText = "هلا والله شلونك؟ اليوم عندنا خوش فكرة... شرايك تسمعها؟",
        aiHintEn = "Kuwaiti Arabic (كويتي طبيعي)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات كويتية طبيعية مثل: الآن=الحين، ماذا=شنو، لماذا=ليش، كيف=شلون، جداً=وايد، جيد=خوش أو زين، ليس=مو، أريد=أبي، حقاً=صج، ما رأيك=شرايك، يوجد=أكو أو فيه، لا يوجد=ماكو، هيا بنا=يلا خلّنا."
    ),
    SYRIA(
        id = "SY",
        nameAr = "سوريا",
        flag = "🇸🇾",
        localePrefix = "ar-SY",
        sampleText = "مرحبا، كيفك؟ اليوم عنا فكرة كتير حلوة... اسمعها منيح!",
        aiHintEn = "Syrian Arabic (سوري شامي طبيعي)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات سورية شامية طبيعية مثل: الآن=هلأ، ماذا=شو، لماذا=ليش، كيف=كيف، جداً=كتير، جيد=منيح، ليس=مو، أريد=بدّي، لكي/لأن=مشان، يوجد=في، لا يوجد=ما في، هذا=هاد، هذه=هاي، هكذا=هيك، أيضاً=كمان."
    );

    companion object {
        fun fromId(id: String): ArabDialect = entries.firstOrNull { it.id == id } ?: EGYPT
    }
}

enum class VoiceCategory(
    val id: String,
    val labelAr: String,
    val shortAr: String,
    val isChild: Boolean,
    val defaultPitchOffset: Int,
    val defaultSpeedOffset: Float
) {
    WOMAN("woman", "بنت / امرأة", "بنت", false, 0, 1.0f),
    MAN("man", "رجل / شاب", "رجل", false, 0, 1.0f),
    BOY("boy", "طفل (ولد)", "طفل", true, 16, 1.08f),
    GIRL("girl", "طفلة (بنت)", "طفلة", true, 18, 1.08f);

    companion object {
        fun fromId(id: String): VoiceCategory = entries.firstOrNull { it.id == id } ?: WOMAN
    }
}

/**
 * Exact 5 styles requested by the user: عادي / ودود / حماسي / هادئ / رسمي
 */
enum class ToneStyle(
    val id: String,
    val labelAr: String,
    val descAr: String,
    val speedDelta: Float,
    val pitchDelta: Int,
    val aiToneEn: String,
    val aiStyleRuleAr: String
) {
    NORMAL(
        id = "normal",
        labelAr = "عادي",
        descAr = "نبرة يومية طبيعية ومتوازنة",
        speedDelta = 0.0f,
        pitchDelta = 0,
        aiToneEn = "natural everyday conversational",
        aiStyleRuleAr = "أسلوب عادي طبيعي كما يتحدث الشخص في يومه العادي، بجمل سلسة ومتوازنة وفواصل خفيفة (،)."
    ),
    FRIENDLY(
        id = "friendly",
        labelAr = "ودود",
        descAr = "دافئة ومبتسمة وقريبة",
        speedDelta = 0.02f,
        pitchDelta = 2,
        aiToneEn = "warm, friendly, smiling, welcoming",
        aiStyleRuleAr = "أسلوب ودود دافئ وقريب من القلب ومبتسم، استخدم عبارات ترحيب أو ألفاظ لطيفة تناسب اللهجة، مع وقفات دافئة (...) وفواصل ناعمة."
    ),
    EXCITED(
        id = "excited",
        labelAr = "حماسي",
        descAr = "حيوية وسريعة ومشوّقة",
        speedDelta = 0.08f,
        pitchDelta = 4,
        aiToneEn = "energetic, excited, enthusiastic, punchy",
        aiStyleRuleAr = "أسلوب حماسي وحيوي ومشوّق! اجعل الجمل قصيرة وإيقاعها نشيطاً، واستخدم علامات التعجب (!) بشكل طبيعي ليشعر المستمع بالطاقة."
    ),
    CALM(
        id = "calm",
        labelAr = "هادئ",
        descAr = "بطيئة ومريحة بوقفات ناعمة",
        speedDelta = -0.09f,
        pitchDelta = -2,
        aiToneEn = "calm, soothing, gentle, unhurried",
        aiStyleRuleAr = "أسلوب هادئ ومريح ورقيق جداً، استخدم نقاط التوقف (...) والفواصل (،) بكثرة متزنة لمنح نفس بطيء ومريح بين الجمل."
    ),
    FORMAL(
        id = "formal",
        labelAr = "رسمي",
        descAr = "مهذبة وواضحة ومرتّبة",
        speedDelta = -0.04f,
        pitchDelta = -1,
        aiToneEn = "polite, respectful, clear, polished",
        aiStyleRuleAr = "أسلوب رسمي ومهذب وواضح ومرتّب دون عامية سوقية أو مبالغة، مع الحفاظ على روح لهجة الدولة ونبرة الاحترام والوضوح التام وعلامات ترقيم دقيقة."
    );

    companion object {
        fun fromId(id: String): ToneStyle = when (id) {
            "natural" -> NORMAL
            "story" -> FRIENDLY
            else -> entries.firstOrNull { it.id == id } ?: NORMAL
        }
    }
}

enum class VoiceEngine(val id: String, val labelAr: String) {
    NUTQ("nutq", "نطق عصبي مجاني"),
    ELEVENLABS("elevenlabs", "ElevenLabs"),
    CUSTOM_SERVER("custom", "خادم خاص");

    companion object {
        fun fromId(id: String): VoiceEngine = entries.firstOrNull { it.id == id } ?: NUTQ
    }
}

data class VoiceSpeaker(
    val id: String,
    val backendVoiceId: String,
    val displayNameAr: String,
    val dialect: ArabDialect,
    val category: VoiceCategory,
    val engine: VoiceEngine,
    val isNativeCategory: Boolean,
    val noteAr: String,
    val recommendedPitch: Int = 0,
    val recommendedSpeed: Float = 1.0f,
    val previewUrl: String? = null
)

data class VoiceClipRecord(
    val id: String,
    val title: String,
    val text: String,
    val originalText: String = "",
    val dialectId: String,
    val categoryId: String,
    val toneId: String = ToneStyle.NORMAL.id,
    val speakerName: String,
    val speakerBackendId: String,
    val engineLabel: String,
    val filePath: String,
    val sizeBytes: Long,
    val durationMs: Int,
    val savedFolderUri: String? = null,
    val savedFolderLabel: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class AppSettings(
    val selectedDialect: ArabDialect = ArabDialect.EGYPT,
    val selectedCategory: VoiceCategory = VoiceCategory.WOMAN,
    val selectedSpeakerId: String = "",
    val selectedTone: ToneStyle = ToneStyle.NORMAL,
    val autoDialectRewrite: Boolean = true,
    val speed: Float = 1.0f,
    val pitch: Int = 0,
    val outputFolderUri: String = "",
    val outputFolderLabel: String = "",
    val elevenLabsApiKey: String = "",
    val customServerUrl: String = "",
    val customServerKey: String = "",
    val clips: List<VoiceClipRecord> = emptyList()
)

sealed interface AiRewriteState {
    data object Idle : AiRewriteState
    data object Loading : AiRewriteState
    data class Streaming(val text: String) : AiRewriteState
    data class Success(
        val originalText: String,
        val text: String,
        val dialectName: String,
        val styleName: String,
        val usedFallback: Boolean = false
    ) : AiRewriteState
    data class Error(val message: String) : AiRewriteState
}

enum class GenerationStage {
    IDLE,
    REWRITING_DIALECT,
    SYNTHESIZING_MP3
}

enum class AppTab(val route: String, val labelAr: String, val titleAr: String) {
    STUDIO("studio", "الاستوديو", "مغير صوت • الاستوديو"),
    VOICES("voices", "الأصوات", "مكتبة الأصوات واللهجات"),
    LIBRARY("library", "المحفوظات", "المقاطع ومجلد الحفظ")
}
