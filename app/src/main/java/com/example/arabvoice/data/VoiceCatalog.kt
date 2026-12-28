package com.example.arabvoice.data

object VoiceCatalog {

    /**
     * 12 genuinely distinct studio-grade human voices per dialect powered by `gemini-3.8-flash-tts`.
     * Covers ALL 4 categories: بنت (3 voices) / رجل (4 voices) / طفل (2 voices) / طفلة (3 voices).
     */
    val geminiStudioSpeakers: List<VoiceSpeaker> = buildList {
        ArabDialect.entries.forEach { dialect ->
            // Women (بنت)
            add(studio(dialect, VoiceCategory.WOMAN, "Aoede", "آية — دافئة وطبيعية", "صوت أنثوي دافئ وعفوي للغاية (Gemini 3.8 Studio)"))
            add(studio(dialect, VoiceCategory.WOMAN, "Sulafat", "سُلاف — حنونة وهادئة", "صوت أنثوي ناعم ومريح للأذن (Gemini 3.8 Studio)"))
            add(studio(dialect, VoiceCategory.WOMAN, "Kore", "ندى — واضحة وواثقة", "صوت أنثوي واضح ومرتّب ومناسب للرسمي (Gemini 3.8 Studio)"))
            add(studio(dialect, VoiceCategory.WOMAN, "Callirrhoe", "سلمى — لطيفة وسلسة", "صوت أنثوي يومي طبيعي يشبه الرسائل الصوتية (Gemini 3.8 Studio)"))

            // Men (رجل)
            add(studio(dialect, VoiceCategory.MAN, "Charon", "كريم — عميق وواقعي", "صوت رجالي عميق وهادئ وموثوق (Gemini 3.8 Studio)"))
            add(studio(dialect, VoiceCategory.MAN, "Achird", "طارق — ودود وعفوي", "صوت رجالي طبيعي ودود وقريب من القلب (Gemini 3.8 Studio)"))
            add(studio(dialect, VoiceCategory.MAN, "Fenrir", "عمر — حماسي وحيوي", "صوت رجالي نشيط ومناسب للإعلانات والحماس (Gemini 3.8 Studio)"))
            add(studio(dialect, VoiceCategory.MAN, "Orus", "أحمد — رسمي وواضح", "صوت رجالي ثابت وواضح ومناسب للأسلوب الرسمي (Gemini 3.8 Studio)"))

            // Boys (طفل)
            add(studio(dialect, VoiceCategory.BOY, "Puck", "يوسف — طفل مرح", "أداء طفل ولد عفوي ومبهج بدون تشويه طبقة (Gemini 3.8 Studio)"))
            add(studio(dialect, VoiceCategory.BOY, "Sadachbia", "آدم — طفل حيوي", "أداء طفل ولد نشيط وطبيعي (Gemini 3.8 Studio)"))

            // Girls (طفلة)
            add(studio(dialect, VoiceCategory.GIRL, "Leda", "لينا — طفلة بريئة", "أداء طفلة مشرقة وبريئة بدون تشويه طبقة (Gemini 3.8 Studio)"))
            add(studio(dialect, VoiceCategory.GIRL, "Zephyr", "جود — طفلة ناعمة", "أداء طفلة لطيفة ومبتسمة (Gemini 3.8 Studio)"))
        }
    }

    private fun studio(
        dialect: ArabDialect,
        category: VoiceCategory,
        voiceName: String,
        shortLabel: String,
        note: String
    ) = VoiceSpeaker(
        id = "gemini_${dialect.id}_${category.id}_$voiceName",
        backendVoiceId = voiceName,
        displayNameAr = "$shortLabel (${dialect.nameAr})",
        dialect = dialect,
        category = category,
        engine = VoiceEngine.GEMINI_STUDIO,
        isNativeCategory = true,
        noteAr = "$note • لهجة ${dialect.nameAr}"
    )

    /**
     * Built-in verified real regional Arabic neural MP3 speakers from Nutq / Azure Neural.
     */
    val defaultNutqSpeakers: List<VoiceSpeaker> = buildList {
        addDialectSet(ArabDialect.EGYPT, "ar-EG-SalmaNeural", "سلمى MP3 (مصرية)", "ar-EG-ShakirNeural", "شاكر MP3 (مصري)", "طفل مصري MP3", "طفلة مصرية MP3")
        addDialectSet(ArabDialect.IRAQ, "ar-IQ-RanaNeural", "رنا MP3 (عراقية)", "ar-IQ-BasselNeural", "باسل MP3 (عراقي)", "طفل عراقي MP3", "طفلة عراقية MP3")
        addDialectSet(ArabDialect.SAUDI, "ar-SA-ZariyahNeural", "زارية MP3 (سعودية)", "ar-SA-HamedNeural", "حامد MP3 (سعودي)", "طفل سعودي MP3", "طفلة سعودية MP3")
        addDialectSet(ArabDialect.ALGERIA, "ar-DZ-AminaNeural", "أمينة MP3 (جزائرية)", "ar-DZ-IsmaelNeural", "إسماعيل MP3 (جزائري)", "طفل جزائري MP3", "طفلة جزائرية MP3")
        addDialectSet(ArabDialect.MOROCCO, "ar-MA-MounaNeural", "منى MP3 (مغربية)", "ar-MA-JamalNeural", "جمال MP3 (مغربي)", "طفل مغربي MP3", "طفلة مغربية MP3")
        addDialectSet(ArabDialect.KUWAIT, "ar-KW-NouraNeural", "نورة MP3 (كويتية)", "ar-KW-FahedNeural", "فهد MP3 (كويتي)", "طفل كويتي MP3", "طفلة كويتية MP3")
        addDialectSet(ArabDialect.SYRIA, "ar-SY-AmanyNeural", "أماني MP3 (سورية)", "ar-SY-LaithNeural", "ليث MP3 (سوري)", "طفل سوري MP3", "طفلة سورية MP3")
    }

    val allDefaultSpeakers: List<VoiceSpeaker> = geminiStudioSpeakers + defaultNutqSpeakers

    private fun MutableList<VoiceSpeaker>.addDialectSet(
        dialect: ArabDialect,
        womanId: String,
        womanName: String,
        manId: String,
        manName: String,
        boyName: String,
        girlName: String
    ) {
        add(VoiceSpeaker("nutq_${dialect.id}_woman_$womanId", womanId, womanName, dialect, VoiceCategory.WOMAN, VoiceEngine.NUTQ, true, "ملف MP3 مباشر • صوت عصبي أصلي لهجة ${dialect.nameAr} بدون تعديل طبقة", 0, 1.0f))
        add(VoiceSpeaker("nutq_${dialect.id}_man_$manId", manId, manName, dialect, VoiceCategory.MAN, VoiceEngine.NUTQ, true, "ملف MP3 مباشر • صوت عصبي أصلي لهجة ${dialect.nameAr} بدون تعديل طبقة", 0, 1.0f))
        add(VoiceSpeaker("nutq_${dialect.id}_boy_$manId", manId, boyName, dialect, VoiceCategory.BOY, VoiceEngine.NUTQ, false, "ضبط لطيف على صوت $manName — لأصوات أطفال واقعية اختر ستوديو بشري HD", 6, 1.03f))
        add(VoiceSpeaker("nutq_${dialect.id}_girl_$womanId", womanId, girlName, dialect, VoiceCategory.GIRL, VoiceEngine.NUTQ, false, "ضبط لطيف على صوت $womanName — لأصوات أطفال واقعية اختر ستوديو بشري HD", 7, 1.03f))
    }

    fun pickDefaultSpeaker(
        speakers: List<VoiceSpeaker>,
        dialect: ArabDialect,
        category: VoiceCategory,
        preferStudioAi: Boolean = true
    ): VoiceSpeaker {
        val preferredEngine = if (preferStudioAi) VoiceEngine.GEMINI_STUDIO else VoiceEngine.NUTQ
        return speakers.firstOrNull {
            it.engine == preferredEngine && it.dialect == dialect && it.category == category
        } ?: speakers.firstOrNull {
            it.dialect == dialect && it.category == category && it.isNativeCategory
        } ?: speakers.firstOrNull {
            it.dialect == dialect && it.category == category
        } ?: speakers.firstOrNull {
            it.dialect == dialect
        } ?: allDefaultSpeakers.first()
    }
}
