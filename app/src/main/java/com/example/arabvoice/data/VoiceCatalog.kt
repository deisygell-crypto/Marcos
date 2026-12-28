package com.example.arabvoice.data

object VoiceCatalog {

    /**
     * Built-in verified real regional Arabic neural speakers from Nutq / Azure Neural.
     * Note on honesty:
     * - WOMAN & MAN entries map to distinct real regional adult speakers (`isNativeCategory = true`).
     * - BOY & GIRL entries honestly mark `isNativeCategory = false` because the free regional
     *   Arabic catalog exposes adult female/male speakers for these 7 countries; youth presets
     *   apply subtle pitch/pace tuning until the user connects ElevenLabs or a custom child voice server.
     */
    val defaultNutqSpeakers: List<VoiceSpeaker> = buildList {
        addDialectSet(
            dialect = ArabDialect.EGYPT,
            womanId = "ar-EG-SalmaNeural",
            womanName = "سلمى (مصرية)",
            manId = "ar-EG-ShakirNeural",
            manName = "شاكر (مصري)",
            boyName = "يوسف — نبرة طفل مصري",
            girlName = "مريم — نبرة طفلة مصرية"
        )
        addDialectSet(
            dialect = ArabDialect.IRAQ,
            womanId = "ar-IQ-RanaNeural",
            womanName = "رنا (عراقية)",
            manId = "ar-IQ-BasselNeural",
            manName = "باسل (عراقي)",
            boyName = "حيدر — نبرة طفل عراقي",
            girlName = "زينب — نبرة طفلة عراقية"
        )
        addDialectSet(
            dialect = ArabDialect.SAUDI,
            womanId = "ar-SA-ZariyahNeural",
            womanName = "زارية (سعودية)",
            manId = "ar-SA-HamedNeural",
            manName = "حامد (سعودي)",
            boyName = "فيصل — نبرة طفل سعودي",
            girlName = "جود — نبرة طفلة سعودية"
        )
        addDialectSet(
            dialect = ArabDialect.ALGERIA,
            womanId = "ar-DZ-AminaNeural",
            womanName = "أمينة (جزائرية)",
            manId = "ar-DZ-IsmaelNeural",
            manName = "إسماعيل (جزائري)",
            boyName = "أمين — نبرة طفل جزائري",
            girlName = "لينا — نبرة طفلة جزائرية"
        )
        addDialectSet(
            dialect = ArabDialect.MOROCCO,
            womanId = "ar-MA-MounaNeural",
            womanName = "منى (مغربية)",
            manId = "ar-MA-JamalNeural",
            manName = "جمال (مغربي)",
            boyName = "آدم — نبرة طفل مغربي",
            girlName = "سارة — نبرة طفلة مغربية"
        )
        addDialectSet(
            dialect = ArabDialect.KUWAIT,
            womanId = "ar-KW-NouraNeural",
            womanName = "نورة (كويتية)",
            manId = "ar-KW-FahedNeural",
            manName = "فهد (كويتي)",
            boyName = "بدر — نبرة طفل كويتي",
            girlName = "دلال — نبرة طفلة كويتية"
        )
        addDialectSet(
            dialect = ArabDialect.SYRIA,
            womanId = "ar-SY-AmanyNeural",
            womanName = "أماني (سورية)",
            manId = "ar-SY-LaithNeural",
            manName = "ليث (سوري)",
            boyName = "كريم — نبرة طفل سوري",
            girlName = "شام — نبرة طفلة سورية"
        )
    }

    private fun MutableList<VoiceSpeaker>.addDialectSet(
        dialect: ArabDialect,
        womanId: String,
        womanName: String,
        manId: String,
        manName: String,
        boyName: String,
        girlName: String
    ) {
        add(
            VoiceSpeaker(
                id = "nutq_${dialect.id}_woman_$womanId",
                backendVoiceId = womanId,
                displayNameAr = womanName,
                dialect = dialect,
                category = VoiceCategory.WOMAN,
                engine = VoiceEngine.NUTQ,
                isNativeCategory = true,
                noteAr = "صوت عصبي أصلي لهجة ${dialect.nameAr}",
                recommendedPitch = 0,
                recommendedSpeed = 1.0f
            )
        )
        add(
            VoiceSpeaker(
                id = "nutq_${dialect.id}_man_$manId",
                backendVoiceId = manId,
                displayNameAr = manName,
                dialect = dialect,
                category = VoiceCategory.MAN,
                engine = VoiceEngine.NUTQ,
                isNativeCategory = true,
                noteAr = "صوت عصبي أصلي لهجة ${dialect.nameAr}",
                recommendedPitch = 0,
                recommendedSpeed = 1.0f
            )
        )
        add(
            VoiceSpeaker(
                id = "nutq_${dialect.id}_boy_$manId",
                backendVoiceId = manId,
                displayNameAr = boyName,
                dialect = dialect,
                category = VoiceCategory.BOY,
                engine = VoiceEngine.NUTQ,
                isNativeCategory = false,
                noteAr = "ضبط نبرة طفل خفيفة على صوت $manName (لصوت طفل حقيقي مستقل أضف ElevenLabs)",
                recommendedPitch = 16,
                recommendedSpeed = 1.08f
            )
        )
        add(
            VoiceSpeaker(
                id = "nutq_${dialect.id}_girl_$womanId",
                backendVoiceId = womanId,
                displayNameAr = girlName,
                dialect = dialect,
                category = VoiceCategory.GIRL,
                engine = VoiceEngine.NUTQ,
                isNativeCategory = false,
                noteAr = "ضبط نبرة طفلة خفيفة على صوت $womanName (لصوت طفلة حقيقي مستقل أضف ElevenLabs)",
                recommendedPitch = 18,
                recommendedSpeed = 1.08f
            )
        )
    }

    fun pickDefaultSpeaker(
        speakers: List<VoiceSpeaker>,
        dialect: ArabDialect,
        category: VoiceCategory
    ): VoiceSpeaker {
        return speakers.firstOrNull { it.dialect == dialect && it.category == category && it.isNativeCategory }
            ?: speakers.firstOrNull { it.dialect == dialect && it.category == category }
            ?: speakers.firstOrNull { it.dialect == dialect }
            ?: defaultNutqSpeakers.first()
    }
}
