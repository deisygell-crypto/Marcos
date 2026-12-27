package com.example.moodvoice.model

enum class VoiceEngineSource(val labelAr: String) {
    EDGE_NEURAL("Nutq Neural حقيقي"),
    ELEVENLABS("ElevenLabs حقيقي"),
    CUSTOM_SERVER("خادم صوتي مخصّص")
}

enum class ArabDialect(
    val code: String,
    val labelAr: String,
    val flag: String,
    val localeTag: String,
    val sampleGreeting: String
) {
    EGYPT("eg", "مصرية", "🇪🇬", "ar-EG", "أهلاً بيك يا صديقي، أنا سلمى باللهجة المصرية جاهزة أحوّل كلامك لبصمة صوتية حقيقية!"),
    ALGERIA("dz", "جزائرية", "🇩🇿", "ar-DZ", "أهلاً بيك، أنا أمينة باللهجة الجزائرية واجدة نحوّل هضرتك لفويس حقيقي!"),
    SYRIA("sy", "سورية", "🇸🇾", "ar-SY", "أهلاً وسهلاً فيك، أنا أماني باللهجة السورية جاهزة حول كلامك لبصمة صوتية حقيقية!"),
    SAUDI("sa", "سعودية", "🇸🇦", "ar-SA", "يا هلا والله، أنا زارية باللهجة السعودية جاهزة أحوّل نصك لبصمة صوتية واضحة!"),
    LEBANON("lb", "لبنانية", "🇱🇧", "ar-LB", "هاي كيفك؟ أنا ليلى باللهجة اللبنانية جاهزة حول كلامك لفويس ناعم!"),
    IRAQ("iq", "عراقية", "🇮🇶", "ar-IQ", "هلو بيك عيني، آني رنا باللهجة العراقية جاهزة أحوّل كلامك لبصمة صوتية!"),
    MOROCCO("ma", "مغربية", "🇲🇦", "ar-MA", "السلام لاباس عليك؟ أنا منى باللهجة المغربية واجدة نحول كلامك لفويس!"),
    TUNISIA("tn", "تونسية", "🇹🇳", "ar-TN", "عسلامة شحوالك؟ أنا ريم باللهجة التونسية حاضرة نحوّل كلامك لبصمة صوتية!"),
    JORDAN("jo", "أردنية", "🇯🇴", "ar-JO", "أهلين فيك، أنا سنا باللهجة الأردنية جاهزة أحوّل كلامك لبصمة صوتية!"),
    UAE("ae", "إماراتية", "🇦🇪", "ar-AE", "يا مرحبا الساع، أنا فاطمة باللهجة الإماراتية جاهزة أحوّل كلامك لفويس!"),
    KUWAIT("kw", "كويتية", "🇰🇼", "ar-KW", "يا هلا فيك، أنا نورة باللهجة الكويتية جاهزة أحوّل نصك لبصمة صوتية!"),
    QATAR("qa", "قطرية", "🇶🇦", "ar-QA", "حياك الله، أنا أمل باللهجة القطرية جاهزة أحوّل كلامك لبصمة صوتية!"),
    BAHRAIN("bh", "بحرينية", "🇧🇭", "ar-BH", "هلا والله، أنا ليلى باللهجة البحرينية جاهزة أحوّل رسالتك لبصمة صوتية!"),
    OMAN("om", "عمانية", "🇴🇲", "ar-OM", "أهلاً وسهلاً، أنا عائشة باللهجة العمانية جاهزة أحوّل كلامك لبصمة صوتية!"),
    LIBYA("ly", "ليبية", "🇱🇾", "ar-LY", "أهلين بيك، أنا إيمان باللهجة الليبية واجدة نحوّل كلامك لبصمة صوتية!"),
    YEMEN("ye", "يمنية", "🇾🇪", "ar-YE", "حياك الله، أنا مريم باللهجة اليمنية جاهزة أحوّل كلامك لبصمة صوتية!"),
    SUDAN("sd", "سودانية", "🇸🇩", "ar-SD", "مرحب بيك، أنا ريم باللهجة السودانية جاهزة أحوّل كلامك لبصمة صوتية!");

    companion object {
        fun fromCode(code: String): ArabDialect = entries.firstOrNull { it.code == code } ?: EGYPT
        fun fromLocalePrefix(locale: String): ArabDialect? {
            val lower = locale.lowercase()
            return entries.firstOrNull { lower.startsWith(it.localeTag.lowercase()) }
        }
    }
}

data class VoicePersona(
    val id: String,
    val nameAr: String,
    val subtitleAr: String,
    val dialect: ArabDialect?,
    val engineSource: VoiceEngineSource,
    val engineVoiceId: String,
    val localeTag: String,
    val sampleText: String,
    val isFemale: Boolean = true
)

/**
 * 100% honest Arabic voice catalog:
 * - Default list contains genuinely distinct regional Arab female neural speakers (zero pitch-shifted clones).
 * - Can be refreshed live from Nutq API (/api/voices) AND extended with ElevenLabs voices or a Custom TTS Server.
 */
object ArabicVoiceCatalog {
    val realEdgeVoices: List<VoicePersona> = listOf(
        VoicePersona("eg_salma", "سلمى", "مصرية أصلية", ArabDialect.EGYPT, VoiceEngineSource.EDGE_NEURAL, "ar-EG-SalmaNeural", "ar-EG", ArabDialect.EGYPT.sampleGreeting),
        VoicePersona("dz_amina", "أمينة", "جزائرية أصلية", ArabDialect.ALGERIA, VoiceEngineSource.EDGE_NEURAL, "ar-DZ-AminaNeural", "ar-DZ", ArabDialect.ALGERIA.sampleGreeting),
        VoicePersona("sy_amany", "أماني", "سورية أصلية", ArabDialect.SYRIA, VoiceEngineSource.EDGE_NEURAL, "ar-SY-AmanyNeural", "ar-SY", ArabDialect.SYRIA.sampleGreeting),
        VoicePersona("sa_zariyah", "زارية", "سعودية أصلية", ArabDialect.SAUDI, VoiceEngineSource.EDGE_NEURAL, "ar-SA-ZariyahNeural", "ar-SA", ArabDialect.SAUDI.sampleGreeting),
        VoicePersona("lb_layla", "ليلى", "لبنانية أصلية", ArabDialect.LEBANON, VoiceEngineSource.EDGE_NEURAL, "ar-LB-LaylaNeural", "ar-LB", ArabDialect.LEBANON.sampleGreeting),
        VoicePersona("iq_rana", "رنا", "عراقية أصلية", ArabDialect.IRAQ, VoiceEngineSource.EDGE_NEURAL, "ar-IQ-RanaNeural", "ar-IQ", ArabDialect.IRAQ.sampleGreeting),
        VoicePersona("ma_mouna", "منى", "مغربية أصلية", ArabDialect.MOROCCO, VoiceEngineSource.EDGE_NEURAL, "ar-MA-MounaNeural", "ar-MA", ArabDialect.MOROCCO.sampleGreeting),
        VoicePersona("tn_reem", "ريم", "تونسية أصلية", ArabDialect.TUNISIA, VoiceEngineSource.EDGE_NEURAL, "ar-TN-ReemNeural", "ar-TN", ArabDialect.TUNISIA.sampleGreeting),
        VoicePersona("jo_sana", "سنا", "أردنية أصلية", ArabDialect.JORDAN, VoiceEngineSource.EDGE_NEURAL, "ar-JO-SanaNeural", "ar-JO", ArabDialect.JORDAN.sampleGreeting),
        VoicePersona("ae_fatima", "فاطمة", "إماراتية أصلية", ArabDialect.UAE, VoiceEngineSource.EDGE_NEURAL, "ar-AE-FatimaNeural", "ar-AE", ArabDialect.UAE.sampleGreeting),
        VoicePersona("kw_noura", "نورة", "كويتية أصلية", ArabDialect.KUWAIT, VoiceEngineSource.EDGE_NEURAL, "ar-KW-NouraNeural", "ar-KW", ArabDialect.KUWAIT.sampleGreeting),
        VoicePersona("qa_amal", "أمل", "قطرية أصلية", ArabDialect.QATAR, VoiceEngineSource.EDGE_NEURAL, "ar-QA-AmalNeural", "ar-QA", ArabDialect.QATAR.sampleGreeting),
        VoicePersona("bh_laila", "ليلى", "بحرينية أصلية", ArabDialect.BAHRAIN, VoiceEngineSource.EDGE_NEURAL, "ar-BH-LailaNeural", "ar-BH", ArabDialect.BAHRAIN.sampleGreeting),
        VoicePersona("om_aysha", "عائشة", "عمانية أصلية", ArabDialect.OMAN, VoiceEngineSource.EDGE_NEURAL, "ar-OM-AyshaNeural", "ar-OM", ArabDialect.OMAN.sampleGreeting),
        VoicePersona("ly_iman", "إيمان", "ليبية أصلية", ArabDialect.LIBYA, VoiceEngineSource.EDGE_NEURAL, "ar-LY-ImanNeural", "ar-LY", ArabDialect.LIBYA.sampleGreeting),
        VoicePersona("ye_maryam", "مريم", "يمنية أصلية", ArabDialect.YEMEN, VoiceEngineSource.EDGE_NEURAL, "ar-YE-MaryamNeural", "ar-YE", ArabDialect.YEMEN.sampleGreeting),
        VoicePersona("sd_reem", "ريم", "سودانية أصلية", ArabDialect.SUDAN, VoiceEngineSource.EDGE_NEURAL, "ar-SD-ReemNeural", "ar-SD", ArabDialect.SUDAN.sampleGreeting)
    )

    val defaultVoice: VoicePersona = realEdgeVoices.first()

    fun findVoice(
        id: String?,
        elevenVoices: List<VoicePersona>,
        customServerVoices: List<VoicePersona> = emptyList(),
        syncedNutqVoices: List<VoicePersona> = emptyList()
    ): VoicePersona {
        if (id.isNullOrBlank()) return defaultVoice
        return customServerVoices.firstOrNull { it.id == id }
            ?: elevenVoices.firstOrNull { it.id == id }
            ?: syncedNutqVoices.firstOrNull { it.id == id }
            ?: realEdgeVoices.firstOrNull { it.id == id }
            ?: defaultVoice
    }
}

data class SynthesizedAudio(
    val bytes: ByteArray,
    val extension: String,
    val mimeType: String,
    val engineLabelAr: String
)

data class BotLogEntry(
    val id: Long,
    val timeLabel: String,
    val message: String,
    val isError: Boolean = false
)

enum class BotRunState {
    STOPPED,
    STARTING,
    RUNNING,
    ERROR
}
