package com.example.sm27.model

/**
 * Custom tactical movement arrow drawn by the manager on the pitch (normalized vertical pitch coords 0..1).
 */
data class RunArrow(
    val id: String,
    val fromX: Float,
    val fromY: Float,
    val toX: Float,
    val toY: Float,
    val kind: RunArrowKind = RunArrowKind.ATTACK_RUN
)

enum class RunArrowKind(val labelAr: String, val colorHex: Long) {
    ATTACK_RUN("اختراق هجومي", 0xFFF5C542),
    PASS_LANE("ممر تمرير", 0xFF10E88A),
    PRESS_TRAP("ضغط/تغطية", 0xFF38BDF8)
}

enum class DefensiveLineHeight(val labelAr: String, val yShift: Float, val offsideTrapBonus: Float) {
    DEEP("دفاع متأخر", -0.07f, 0.90f),
    NORMAL("متوسط", 0.0f, 1.00f),
    HIGH("خط متقدم جداً", 0.11f, 1.12f)
}

enum class TacklingIntensity(val labelAr: String, val foulMod: Float, val winBallBonus: Float) {
    CAREFUL("حذر", 0.72f, 0.95f),
    BALANCED("متوازن", 1.00f, 1.00f),
    AGGRESSIVE("شرس/قتالي", 1.45f, 1.12f)
}

enum class AttackApproach(val labelAr: String, val shotBonus: Float, val crossBonus: Float) {
    WORK_INTO_BOX("الدخول لمنطقة الجزاء", 0.94f, 0.90f),
    EARLY_CROSSES("عرضيات مبكرة", 1.02f, 1.25f),
    SHOOT_ON_SIGHT("تسديد من بعيد", 1.20f, 0.85f)
}

/**
 * Iconic modern European manager tactical presets.
 */
enum class ManagerPreset(
    val id: String,
    val coachNameAr: String,
    val styleTitleAr: String,
    val descAr: String,
    val formation: FormationType,
    val mentality: Mentality,
    val buildUp: BuildUpStyle,
    val pressing: PressingStyle,
    val tempo: TempoStyle,
    val width: PitchWidth,
    val attackFocus: AttackFocus,
    val lineHeight: DefensiveLineHeight,
    val tackling: TacklingIntensity,
    val attackApproach: AttackApproach
) {
    FLICK(
        "flick", "هانز فليك", "ضغط عالٍ وخط متقدم",
        "4-2-3-1 مصيدة تسلل جريئة وهجوم مباشر وسريع.",
        FormationType.F4231, Mentality.ATTACKING, BuildUpStyle.DIRECT, PressingStyle.HIGH,
        TempoStyle.FAST, PitchWidth.WIDE, AttackFocus.BALANCED,
        DefensiveLineHeight.HIGH, TacklingIntensity.AGGRESSIVE, AttackApproach.EARLY_CROSSES
    ),
    GUARDIOLA(
        "pep", "بيب غوارديولا", "استحواذ وتيكي تاكا",
        "4-3-3 بناء قصير من الخلف وتدرّج صبور بالكرة.",
        FormationType.F433, Mentality.POSSESSION, BuildUpStyle.SHORT, PressingStyle.HIGH,
        TempoStyle.SLOW, PitchWidth.WIDE, AttackFocus.CENTER,
        DefensiveLineHeight.HIGH, TacklingIntensity.BALANCED, AttackApproach.WORK_INTO_BOX
    ),
    MOURINHO(
        "mou", "جوزيه مورينيو", "كتلة دفاعية ومرتدات",
        "5-3-2 إغلاق المساحات وضرب الخصم بالتحولات السريعة.",
        FormationType.F532, Mentality.DEFENSIVE, BuildUpStyle.DIRECT, PressingStyle.LOW,
        TempoStyle.NORMAL, PitchWidth.NARROW, AttackFocus.CENTER,
        DefensiveLineHeight.DEEP, TacklingIntensity.AGGRESSIVE, AttackApproach.EARLY_CROSSES
    ),
    KLOPP(
        "klopp", "يورغن كلوب", "غيغن بريس (ضغط مضاد)",
        "4-3-3 ضغط خانق بعد فقدان الكرة وانطلاقات نارية.",
        FormationType.F433, Mentality.ATTACKING, BuildUpStyle.DIRECT, PressingStyle.HIGH,
        TempoStyle.FAST, PitchWidth.WIDE, AttackFocus.BALANCED,
        DefensiveLineHeight.HIGH, TacklingIntensity.AGGRESSIVE, AttackApproach.SHOOT_ON_SIGHT
    ),
    ANCELOTTI(
        "carlo", "كارلو أنشيلوتي", "مرونة متوازنة",
        "4-3-3 حرية هجومية للأجنحة واتزان ذكي في الوسط.",
        FormationType.F433, Mentality.BALANCED, BuildUpStyle.MIXED, PressingStyle.NORMAL,
        TempoStyle.NORMAL, PitchWidth.BALANCED, AttackFocus.LEFT,
        DefensiveLineHeight.NORMAL, TacklingIntensity.CAREFUL, AttackApproach.WORK_INTO_BOX
    ),
    ALONSO(
        "xabi", "تشابي ألونسو", "أظهرة هجومية وسيطرة",
        "3-5-2 كثافة في الوسط وانطلاقات متواصلة من الأطراف.",
        FormationType.F352, Mentality.POSSESSION, BuildUpStyle.SHORT, PressingStyle.HIGH,
        TempoStyle.NORMAL, PitchWidth.WIDE, AttackFocus.BALANCED,
        DefensiveLineHeight.HIGH, TacklingIntensity.BALANCED, AttackApproach.WORK_INTO_BOX
    ),
    SIMEONE(
        "cholo", "دييغو سيميوني", "صلابة وقتالية",
        "4-4-2 التزام دفاعي حديدي وتدخلات قتالية.",
        FormationType.F442, Mentality.DEFENSIVE, BuildUpStyle.MIXED, PressingStyle.NORMAL,
        TempoStyle.NORMAL, PitchWidth.NARROW, AttackFocus.BALANCED,
        DefensiveLineHeight.DEEP, TacklingIntensity.AGGRESSIVE, AttackApproach.EARLY_CROSSES
    );

    fun toTactics(keepArrows: List<RunArrow> = emptyList()): TacticsConfig = TacticsConfig(
        formation = formation,
        mentality = mentality,
        buildUp = buildUp,
        pressing = pressing,
        tempo = tempo,
        width = width,
        attackFocus = attackFocus,
        lineHeight = lineHeight,
        tackling = tackling,
        attackApproach = attackApproach,
        presetNameAr = coachNameAr,
        runArrows = keepArrows
    )
}

/**
 * Daily training schedule sessions affecting stamina, injury risk, morale, and continuous player dev (up to 100 OVR until age 33!).
 */
enum class TrainingFocus(
    val titleAr: String,
    val descAr: String,
    val devGain: Int,
    val staminaDelta: Int,
    val moraleDelta: Int,
    val injuryRiskPct: Float,
    val healDaysBonus: Int
) {
    FITNESS("تدريب بدني عالي", "يرفع اللياقة والسرعة والقوة • جهد بدني مرتفع", 18, -11, -1, 0.09f, 0),
    ATTACKING("تدريب هجومي وإنهاء", "يركز على التسديد والتحركات داخل الصندوق", 22, -7, 2, 0.04f, 0),
    DEFENSIVE("تدريب دفاعي وتنظيمي", "يحسّن التغطية وافتكاك الكرة وخط الدفاع", 22, -6, 1, 0.04f, 0),
    TACTICAL("حصة تكتيكية وبناء لعب", "تطور التمرير والانسجام التكتيكي للفريق", 16, -5, 4, 0.02f, 0),
    REST_RECOVERY("يوم راحة واستشفاء", "يعيد اللياقة ويسرّع علاج الإصابات ويرفع المعنويات", 0, +20, +6, 0f, 3)
}

enum class InjurySeverity(val labelAr: String, val minDays: Int, val maxDays: Int, val reasonsAr: List<String>) {
    MINOR("إصابة خفيفة", 2, 8, listOf("إجهاد عضلي خفيف", "كدمة في الكاحل", "شد في عضلة الساق")),
    MEDIUM("إصابة متوسطة", 12, 28, listOf("تمزق عضلي في الفخذ", "التواء في أربطة الكاحل", "التهاب وتر الركبة")),
    LONG("إصابة طويلة", 35, 90, listOf("قطع جزئي في الرباط الصليبي", "كسر في مشط القدم", "تمزق قوي في العضلة الضامة"))
}

data class ManagerStats(
    val matches: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0
) {
    val winRatePct: Int get() = if (matches == 0) 0 else ((wins.toFloat() / matches) * 100f).toInt()
}

data class ClubHonors(
    val leagueTitles: Int = 0,
    val uclTitles: Int = 0,
    val uelTitles: Int = 0,
    val domesticCups: Int = 0
) {
    val totalTitles: Int get() = leagueTitles + uclTitles + uelTitles + domesticCups
}

enum class TouchlineShout(
    val labelAr: String,
    val commentaryAr: String,
    val attackBoost: Float,
    val defenseBoost: Float,
    val tempoBoost: Float,
    val staminaCost: Float
) {
    PUSH_FORWARD("اضغط للأمام!", "المدرب يصرخ من خط التماس: «اضغطوا للأمام والعبوا في ملعب الخصم!»", 1.14f, 0.90f, 1.12f, 0.25f),
    KEEP_POSSESSION("حافظوا على الكرة", "توجيه من خط التماس: «هدّئوا الإيقاع وتناقلوا الكرة بثقة!»", 0.96f, 1.06f, 0.86f, -0.05f),
    PARK_BUS("أغلقوا المساحات", "تعليمات دفاعية صارمة: «ارجعوا للخلف وأغلقوا كل المنافذ!»", 0.80f, 1.22f, 0.84f, -0.10f),
    USE_WINGS("العبوا على الأطراف", "المدرب يوجّه اللاعبين لفتح الملعب والاعتماد على العرضيات السريعة!", 1.08f, 0.98f, 1.06f, 0.12f),
    SHOOT_SIGHT("سدّدوا من بعيد", "تعليمات واضحة من المنطقة الفنية: «جرّبوا التسديد من خارج المنطقة!»", 1.16f, 0.95f, 1.15f, 0.14f),
    ENCOURAGE("حماس وتركيز!", "المدرب يصفق للاعبين ويبث الحماس في أرجاء الملعب!", 1.06f, 1.05f, 1.03f, -0.06f)
}

enum class TransferWindow(val labelAr: String, val isOpen: Boolean) {
    SUMMER("الانتقالات الصيفية مفتوحة", true),
    WINTER("الانتقالات الشتوية مفتوحة", true),
    CLOSED("النافذة مغلقة (الأحرار فقط)", false);

    companion object {
        fun forMatchday(matchday: Int): TransferWindow = when {
            matchday <= 4 -> SUMMER
            matchday in 10..13 -> WINTER
            else -> CLOSED
        }
    }
}

enum class SquadTier(val labelAr: String) {
    FIRST_TEAM("الفريق الأول"),
    U21("تحت 21"),
    U19("تحت 19")
}

enum class CompetitionType(val labelAr: String, val shortCode: String, val accentHex: Long, val isKnockout: Boolean) {
    LEAGUE("الدوري", "LG", 0xFF10E88A, false),
    DOMESTIC_CUP("الكأس المحلية", "CUP", 0xFF38BDF8, true),
    UCL("دوري أبطال أوروبا", "UCL", 0xFF60A5FA, true),
    UEL("الدوري الأوروبي", "UEL", 0xFFFB923C, true),
    UECL("دوري المؤتمرات الأوروبية", "UECL", 0xFF4ADE80, true),
    INTERNATIONAL("مباراة دولية / منتخب", "INT", 0xFFF5C542, true)
}

enum class LeagueRegion(val labelAr: String) {
    ALL("الكل"),
    TOP5_T1("الخمس الكبرى"),
    TOP5_T2("الدرجة الثانية"),
    ARAB("العربية وتركيا"),
    EUROPE_EXTRA("أوروبا الأخرى")
}

data class LeagueDef(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val countryCode: String,
    val tier: Int,
    val region: LeagueRegion,
    val accentHex: Long
)

data class CupFixture(
    val id: String,
    val competition: CompetitionType,
    val roundLabelAr: String,
    val roundIndex: Int,
    val homeClubId: String,
    val awayClubId: String,
    val played: Boolean = false,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val penaltyNote: String? = null
)

data class NationalTeam(
    val id: String,
    val nameAr: String,
    val shortCode: String,
    val countryCode: String,
    val regionLabelAr: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val rating: Int,
    val squad: List<Player>
)

enum class FacilityKind(val titleAr: String, val descAr: String) {
    STADIUM("الملعب", "يزيد الطاقة الاستيعابية وعائدات التذاكر"),
    TRAINING("منشآت التدريب", "تسرّع التطور اليومي نحو 100 طاقة حتى عمر 33"),
    ACADEMY("الأكاديمية والفرق السنية", "تُخرج مواهب أقوى في فريقي U19 و U21 وتسرّع نضجهم"),
    MEDICAL("المستشفى والمركز الطبي", "يعالج الإصابات القصيرة والطويلة سريعاً ويحمي اللاعبين"),
    SCOUTING("منطقة الكشافة", "تخفض أسعار الانتقالات وتكشف المواهب المخفية والأحرار"),
    SPONSOR("منطقة الرعاية والتجارة", "ترفع دخل الرعاة والإعلانات بعد كل جولة");

    fun costForLevel(level: Int): Float = when (this) {
        STADIUM -> 16f + level * 14f
        TRAINING -> 12f + level * 11f
        ACADEMY -> 13f + level * 12f
        MEDICAL -> 11f + level * 10f
        SCOUTING -> 10f + level * 9f
        SPONSOR -> 14f + level * 13f
    }
}
