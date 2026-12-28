package com.example.arabvoice.data

enum class ArabDialect(
    val id: String,
    val nameAr: String,
    val flag: String,
    val localePrefix: String,
    val sampleText: String,
    val aiHintEn: String,
    val directorAccentEn: String,
    val vocabRulesAr: String
) {
    EGYPT(
        id = "EG",
        nameAr = "مصر",
        flag = "🇪🇬",
        localePrefix = "ar-EG",
        sampleText = "إزيك يا صاحبي؟ النهارده عندنا فكرة حلوة أوي، خلينا نسمعها سوا.",
        aiHintEn = "Egyptian Arabic (مصري قاهري طبيعي)",
        directorAccentEn = "authentic everyday Cairo Egyptian Arabic accent (pronouncing ج as hard /g/, ق softly as glottal stop when natural, relaxed Egyptian rhythm)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات مصرية يومية طبيعية مثل: أريد=عايز، الآن=دلوقتي، ماذا=إيه، لماذا=ليه، كيف=إزاي، جداً=أوي أو جداً، ليس=مِش، هذا=ده، هذه=دي، هكذا=كده، لكي/لأن=عشان، ذهب=راح، يوجد=فيه، يجب=لازم، جميل=حلو، سريعاً=بسرعة، معاً=سوا."
    ),
    IRAQ(
        id = "IQ",
        nameAr = "العراق",
        flag = "🇮🇶",
        localePrefix = "ar-IQ",
        sampleText = "هلو شلونك عيني؟ اليوم عدنا موضوع كلش حلو، اسمعه ويانا.",
        aiHintEn = "Iraqi Arabic (عراقي بغدادي طبيعي)",
        directorAccentEn = "authentic everyday Baghdad Iraqi Arabic accent (natural Iraqi melody, گ sound where natural, warm Mesopotamian cadence)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات عراقية طبيعية مثل: أريد=أريد أو حاب، الآن=هسه، ماذا=شنو، لماذا=ليش، كيف=شلون، جداً=كلش، ليس=مو، هذا=هذا، هذه=هاي، هكذا=هيج، لأن/لكي=علمود أو حتى، يوجد=أكو، لا يوجد=ماكو، جيد=زين، معنا=ويانا، سريعاً=بسرعة."
    ),
    SAUDI(
        id = "SA",
        nameAr = "السعودية",
        flag = "🇸🇦",
        localePrefix = "ar-SA",
        sampleText = "يا هلا وغلا، كيف حالك؟ اليوم عندنا سالفة مرة حلوة، خلنا نسمعها.",
        aiHintEn = "Saudi Arabic (سعودي طبيعي واضح ومألوف)",
        directorAccentEn = "authentic natural Saudi Arabic accent (warm Najdi/Hejazi conversational rhythm, clear relaxed phrasing)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات سعودية طبيعية مفهومة مثل: الآن=الحين، ماذا=وش، لماذا=ليه، كيف=كيف أو وشلون، جداً=مرّة، ليس=مو، هذا=هذا، هذه=ذي أو هذي، لأن/لكي=عشان، أريد=أبي أو أبغى، يوجد=فيه، لا يوجد=ما فيه، جميل=حلو، هيا بنا=خلّنا."
    ),
    ALGERIA(
        id = "DZ",
        nameAr = "الجزائر",
        flag = "🇩🇿",
        localePrefix = "ar-DZ",
        sampleText = "واش راك خويا؟ اليوم جبنالكم فكرة هايلة بزاف، اسمعها مليح.",
        aiHintEn = "Algerian Arabic (دارجة جزائرية طبيعية ومفهومة)",
        directorAccentEn = "authentic natural Algerian Darija accent (smooth North African Algerian melody and crisp consonants)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات جزائرية سلسة ومفهومة مثل: الآن=درك، ماذا=واش، لماذا=علاش، كيف=كيفاش، جداً=بزاف، ليس=ماشي، هذا=هادا، هذه=هادي، أريد=حاب أو راني باغي، جيد=مليح أو هايل، يوجد=كاين، لا يوجد=ماكانش، فقط=برك، هكذا=هكا."
    ),
    MOROCCO(
        id = "MA",
        nameAr = "المغرب",
        flag = "🇲🇦",
        localePrefix = "ar-MA",
        sampleText = "السلام، كي داير؟ اليوم عندنا واحد الفكرة زوينة بزاف، سمع معايا.",
        aiHintEn = "Moroccan Arabic (دارجة مغربية واضحة ومفهومة)",
        directorAccentEn = "authentic natural Moroccan Darija accent (flowing Moroccan rhythm, warm conversational cadence)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات مغربية طبيعية مثل: الآن=دابا، ماذا=شنو أو آش، لماذا=علاش، كيف=كيفاش أو كي داير، جداً=بزاف، ليس=ماشي، جميل=زوين، جيد=مزيان، أريد=بغيت، يوجد=كاين، لا يوجد=ما كاينش، حسناً=واخا، كثيراً=بزاف، هكذا=هكا."
    ),
    KUWAIT(
        id = "KW",
        nameAr = "الكويت",
        flag = "🇰🇼",
        localePrefix = "ar-KW",
        sampleText = "هلا والله شلونك؟ اليوم عندنا خوش فكرة، شرايك تسمعها؟",
        aiHintEn = "Kuwaiti Arabic (كويتي طبيعي)",
        directorAccentEn = "authentic everyday Kuwaiti Gulf Arabic accent (relaxed Kuwaiti intonation, natural 'ch'/Gulf melody when fitting)",
        vocabRulesAr = "استبدل كلمات الفصحى أو أي لهجة أخرى بكلمات كويتية طبيعية مثل: الآن=الحين، ماذا=شنو، لماذا=ليش، كيف=شلون، جداً=وايد، جيد=خوش أو زين، ليس=مو، أريد=أبي، حقاً=صج، ما رأيك=شرايك، يوجد=أكو أو فيه، لا يوجد=ماكو، هيا بنا=يلا خلّنا."
    ),
    SYRIA(
        id = "SY",
        nameAr = "سوريا",
        flag = "🇸🇾",
        localePrefix = "ar-SY",
        sampleText = "مرحبا، كيفك؟ اليوم عنا فكرة كتير حلوة، اسمعها منيح.",
        aiHintEn = "Syrian Arabic (سوري شامي طبيعي)",
        directorAccentEn = "authentic everyday Damascene Syrian Levantine Arabic accent (soft gentle Levantine cadence, glottal qāf)",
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
    /** Gentle non-metallic offset only used for Nutq fallback engine (Gemini Studio needs 0!). */
    val defaultPitchOffset: Int,
    val defaultSpeedOffset: Float
) {
    WOMAN("woman", "بنت / امرأة", "بنت", false, 0, 1.0f),
    MAN("man", "رجل / شاب", "رجل", false, 0, 1.0f),
    BOY("boy", "طفل (ولد)", "طفل", true, 6, 1.03f),
    GIRL("girl", "طفلة (بنت)", "طفلة", true, 7, 1.03f);

    companion object {
        fun fromId(id: String): VoiceCategory = entries.firstOrNull { it.id == id } ?: WOMAN
    }
}

/**
 * Exact 5 styles requested by the user: عادي / ودود / حماسي / هادئ / رسمي.
 * Zero artificial pitch shifts on adult styles so neural speech stays completely natural without metallic distortion.
 */
enum class ToneStyle(
    val id: String,
    val labelAr: String,
    val descAr: String,
    val speedDelta: Float,
    val pitchDelta: Int,
    val aiToneEn: String,
    val directorDirectionEn: String,
    val aiStyleRuleAr: String
) {
    NORMAL(
        id = "normal",
        labelAr = "عادي",
        descAr = "نبرة يومية طبيعية ومتوازنة",
        speedDelta = 0.0f,
        pitchDelta = 0,
        aiToneEn = "natural everyday conversational",
        directorDirectionEn = "Speak casually and naturally like a real person chatting in daily life, relaxed balanced pace, subtle human breathing.",
        aiStyleRuleAr = "أسلوب عادي طبيعي كما يتحدث الشخص في يومه العادي، بجمل سلسة ومتوازنة وفواصل خفيفة (،)."
    ),
    FRIENDLY(
        id = "friendly",
        labelAr = "ودود",
        descAr = "دافئة ومبتسمة وقريبة",
        speedDelta = 0.0f,
        pitchDelta = 0,
        aiToneEn = "warm, friendly, smiling, welcoming",
        directorDirectionEn = "Speak with a genuine gentle smile in your voice, warm, welcoming, caring, and approachable like talking to a close friend.",
        aiStyleRuleAr = "أسلوب ودود دافئ وقريب من القلب ومبتسم، بألفاظ لطيفة تناسب اللهجة، مع فواصل ناعمة دون تكرار مبالغ فيه لنقاط التوقف."
    ),
    EXCITED(
        id = "excited",
        labelAr = "حماسي",
        descAr = "حيوية وسريعة ومشوّقة",
        speedDelta = 0.04f,
        pitchDelta = 0,
        aiToneEn = "energetic, excited, enthusiastic, punchy",
        directorDirectionEn = "Speak with genuine lively excitement and bright energy, engaging upward inflection, slightly brisker tempo, completely believable and unforced.",
        aiStyleRuleAr = "أسلوب حماسي وحيوي ومشوّق! اجعل الجمل قصيرة وإيقاعها نشيطاً، واستخدم علامات التعجب (!) باعتدال واقعي."
    ),
    CALM(
        id = "calm",
        labelAr = "هادئ",
        descAr = "بطيئة ومريحة بوقفات ناعمة",
        speedDelta = -0.06f,
        pitchDelta = 0,
        aiToneEn = "calm, soothing, gentle, unhurried",
        directorDirectionEn = "Speak softly, calmly, and peacefully with relaxed breathing and gentle natural pauses between phrases.",
        aiStyleRuleAr = "أسلوب هادئ ومريح ورقيق جداً، استخدم فواصل ناعمة (،) ونقطة في نهاية الجملة لمنح نفس بطيء ومريح."
    ),
    FORMAL(
        id = "formal",
        labelAr = "رسمي",
        descAr = "مهذبة وواضحة ومرتّبة",
        speedDelta = -0.03f,
        pitchDelta = 0,
        aiToneEn = "polite, respectful, clear, polished",
        directorDirectionEn = "Speak politely, clearly, and confidently with composed articulation and respectful warmth — still human, never robotic.",
        aiStyleRuleAr = "أسلوب رسمي ومهذب وواضح ومرتّب دون عامية مبالغ فيها، مع الحفاظ على روح لهجة الدولة ونبرة الاحترام والوضوح التام."
    );

    companion object {
        fun fromId(id: String): ToneStyle = when (id) {
            "natural" -> NORMAL
            "story" -> FRIENDLY
            else -> entries.firstOrNull { it.id == id } ?: NORMAL
        }
    }
}

enum class VoiceEngine(val id: String, val labelAr: String, val fileExtension: String, val mimeType: String) {
    GEMINI_STUDIO("gemini_studio", "ستوديو بشري (Gemini AI)", "wav", "audio/wav"),
    NUTQ("nutq", "نطق عصبي MP3", "mp3", "audio/mpeg"),
    ELEVENLABS("elevenlabs", "ElevenLabs MP3", "mp3", "audio/mpeg"),
    CUSTOM_SERVER("custom", "خادم خاص MP3", "mp3", "audio/mpeg");

    companion object {
        fun fromId(id: String): VoiceEngine = entries.firstOrNull { it.id == id } ?: GEMINI_STUDIO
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
    val mimeType: String = "audio/mpeg",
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
    val preferStudioAiVoice: Boolean = true,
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
