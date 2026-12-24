package com.example.sm27.model

import kotlin.math.abs

/**
 * Individual tactical instruction layered on top of PlayerRole for granular movement & ideas.
 */
enum class PlayerInstruction(
    val code: String,
    val labelAr: String,
    val descAr: String,
    val attackMod: Float = 0f,
    val defenseMod: Float = 0f,
    val passBonus: Float = 0f,
    val shotBonus: Float = 0f,
    val pressBonus: Float = 0f
) {
    BALANCED("STD", "متوازن", "يتصرف حسب أسلوب الفريق العام"),
    HOLD_POSITION("HOLD", "التزم بالمركز", "يحافظ على التوازن الدفاعي ولا يترك منطقته", defenseMod = 0.05f, attackMod = -0.02f),
    GET_FORWARD("FWD", "انطلاق للأمام", "يتقدم بكثافة لمنطقة الخصم عند الاستحواذ", attackMod = 0.05f, defenseMod = -0.03f, shotBonus = 0.03f),
    ROAM_FREE("FREE", "حرية التحرك", "حرية تامة بين الخطوط لصناعة الفرص", attackMod = 0.04f, passBonus = 0.05f),
    STAY_WIDE("WIDE", "الزم الخط", "يفتح عرض الملعب ويستهدف العرضيات", passBonus = 0.04f, attackMod = 0.02f),
    CUT_INSIDE("CUT", "اختراق للعمق", "يدخل للداخل بحثاً عن التسديد المباشر", shotBonus = 0.05f, attackMod = 0.03f),
    MAN_MARK("MARK", "رقابة لصيقة", "يضغط بقوة على أخطر لاعبي الخصم", defenseMod = 0.05f, pressBonus = 0.06f),
    SHOOT_MORE("SHOT", "سدّد أكثر", "يشجّع على التسديد من أي زاوية متاحة", shotBonus = 0.06f, passBonus = -0.02f),
    PLAY_SAFE("SAFE", "تمريرات آمنة", "يقلل المخاطرة ويحافظ على الاستحواذ", passBonus = 0.06f, shotBonus = -0.03f)
}

/**
 * Custom tactic saved by the user so they can build, name, keep, and switch between multiple blueprints.
 */
data class SavedTactic(
    val id: String,
    val nameAr: String,
    val ideaNotesAr: String,
    val tactics: TacticsConfig
)

/**
 * Half-time locker-room team talk options impacting the 2nd half performance.
 */
enum class TeamTalkOption(
    val labelAr: String,
    val descAr: String,
    val quoteAr: String,
    val attackBoost: Float,
    val defenseBoost: Float,
    val staminaDelta: Int,
    val moraleDelta: Int
) {
    MOTIVATE(
        labelAr = "حماس وإيمان بالفوز",
        descAr = "يرفع الروح الهجومية والإصرار في الشوط الثاني",
        quoteAr = "«أنتم الأفضل في الملعب! اخرجوا الآن واقلبوا النتيجة بشخصية البطل!»",
        attackBoost = 1.12f, defenseBoost = 1.03f, staminaDelta = 4, moraleDelta = 6
    ),
    DEMAND_MORE(
        labelAr = "غضب ومطالبة بالمزيد",
        descAr = "خطاب صارم يوقظ الدفاع والضغط بقوة",
        quoteAr = "«هذا المستوى غير مقبول أبداً! أريد قتالية مضاعفة في كل كرة خلال الشوط الثاني!»",
        attackBoost = 1.08f, defenseBoost = 1.12f, staminaDelta = -2, moraleDelta = 2
    ),
    CALM_TACTICAL(
        labelAr = "هدوء وتركيز تكتيكي",
        descAr = "يحافظ على اللياقة والانضباط الدفاعي والتمريرات",
        quoteAr = "«تنفّسوا بهدوء.. التزموا بالرسم التكتيكي والمساحات وستأتي الأهداف وحدها.»",
        attackBoost = 1.04f, defenseBoost = 1.10f, staminaDelta = 8, moraleDelta = 4
    ),
    PRAISE(
        labelAr = "إشادة ودعم نفسي",
        descAr = "يثبّت الثقة عندما يكون الفريق متقدماً أو يلعب جيداً",
        quoteAr = "«شوط أول رائع جداً! واصلوا بنفس الثقة والاستمتاع بالكرة وحافظوا على الفوز.»",
        attackBoost = 1.05f, defenseBoost = 1.06f, staminaDelta = 6, moraleDelta = 8
    ),
    ALL_OUT_FIRE(
        labelAr = "مغامرة هجومية شاملة",
        descAr = "دفعة هجومية قصوى مع مخاطرة دفاعية واضحة",
        quoteAr = "«لا يوجد وقت للتراجع! ادفعوا بكل الخطوط للأمام وهزّوا الشباك الآن!»",
        attackBoost = 1.20f, defenseBoost = 0.88f, staminaDelta = -5, moraleDelta = 3
    )
}

/**
 * Fictional simulated Club Presidency personality shaping board pressure, transfer politics, and demands.
 */
enum class PresidentPersonality(val labelAr: String, val descAr: String, val patienceBase: Int) {
    GALACTICO("رئيس صفقات كبرى", "يطالب بالنجوم والكرة الهجومية والمنافسة الفورية", 68),
    ECONOMY("إدارة مالية صارمة", "تفضل التوازن المالي وبيع النجوم بأسعار مرتفعة", 78),
    YOUTH_FIRST("راعي الأكاديمية", "يشترط تطوير المواهب وإشراك لاعبي U21/U19", 82),
    IMPATIENT("رئاسة متسرعة", "صبر قصير جداً وتهدد بالإقالة عند أول تعثر", 56),
    AMBITION("رئيس طموح ومنظم", "يدعم المشروع الطويل مقابل أهداف واضحة", 75)
}

data class ClubPresident(
    val nameAr: String,
    val titleAr: String = "رئيس النادي",
    val personality: PresidentPersonality = PresidentPersonality.AMBITION,
    val patiencePct: Int = 74,
    val approvalPct: Int = 78,
    val objectiveAr: String = "إنهاء الموسم في المراكز المتقدمة",
    val directiveAr: String = "الإدارة تتابع النتائج والانسجام التكتيكي وتعد بمكافآت عند الفوز.",
    val pressureLevelAr: String = "متوسط"
)

enum class UnionDemandCategory(val labelAr: String) {
    WAGES("مكافآت ورواتب"),
    REST("راحة واستشفاء"),
    PLAYTIME("فرص لعب"),
    TACTICS("الخطط والتكتيك"),
    MORALE("روح غرفة الملابس")
}

data class UnionDemand(
    val id: String,
    val titleAr: String,
    val bodyAr: String,
    val category: UnionDemandCategory,
    val affectedPlayerName: String = "",
    val acceptLabelAr: String = "الموافقة وتلبية المطلب",
    val rejectLabelAr: String = "الرفض وفرض الانضباط",
    val costM: Float = 0f,
    val createdDay: Int = 1
)

/**
 * Strong Players' Union / Dressing Room power dynamics that can push back against the manager.
 */
data class SquadUnionState(
    val powerPct: Int = 64,
    val unityPct: Int = 76,
    val satisfactionPct: Int = 74,
    val captainName: String = "",
    val strikeRiskPct: Int = 12,
    val activeDemand: UnionDemand? = null,
    val resolvedCount: Int = 0,
    val lastOutcomeAr: String = "نقابة اللاعبين مستقرة وتنتظر الحفاظ على اللياقة والنتائج."
)

object PresidencyCatalog {
    private val arabPresidents = listOf(
        "الشيخ ناصر الكعبي", "د. طارق السعدون", "م. خالد العبيدي", "الأستاذ كريم منصور",
        "فيصل القحطاني", "عادل الزروالي", "سالم الدوسري الأسبق", "حسين الجبوري",
        "محمود الخطيب الفخري", "د. ياسر الحربي", "طارق أبو الحسن"
    )
    private val euroPresidents = listOf(
        "كارلوس ميندوزا", "ماركو بيلوتّي", "إدوارد هاريسون", "هنريك كراوس",
        "لوران ديبوا", "فابيو رومانو الأب", "روبرتو فاسكيز", "آرثر بينيت",
        "كريستيان فالكو", "ستيفانو ماريني", "خافيير كاستييو"
    )

    fun buildForClub(club: Club): ClubPresident {
        val h = abs(club.id.hashCode())
        val isArab = club.countryCode in setOf("IRQ", "EGY", "KSA", "MAR", "ALG", "JOR", "TUN")
        val pool = if (isArab) arabPresidents else euroPresidents
        val name = pool[h % pool.size]
        val personality = PresidentPersonality.entries[(h / 7) % PresidentPersonality.entries.size]
        val obj = when {
            club.reputation >= 88 -> "التتويج بالدوري والوصول بعيداً في الأبطال"
            club.reputation >= 78 -> "المنافسة على المقاعد الأوروبية أو المربع الذهبي"
            club.reputation >= 66 -> "ضمان مركز متقدم وتطوير قيمة التشكيلة"
            else -> "البقاء في الدرجة وتحقيق نتائج مشرفة"
        }
        val directive = when (personality) {
            PresidentPersonality.GALACTICO -> "الرئاسة تريد صفقات ثقيلة وكرة هجومية ممتعة للجماهير."
            PresidentPersonality.ECONOMY -> "حافظ على الميزانية ولا تدفع فوق القيمة الواقعية في السوق."
            PresidentPersonality.YOUTH_FIRST -> "امنح شباب الأكاديمية فرصاً حقيقية قبل مطالبتنا بأموال إضافية."
            PresidentPersonality.IMPATIENT -> "لا مجال لسلسلة هزائم — قرار الإقالة سيكون سريعاً إذا تراجع المركز!"
            PresidentPersonality.AMBITION -> "نبني مشروعاً متكاملاً.. أرِنا هوية تكتيكية واضحة داخل الملعب."
        }
        return ClubPresident(
            nameAr = name,
            titleAr = "رئيس نادي ${club.nameAr} (إدارة محاكاة)",
            personality = personality,
            patiencePct = personality.patienceBase,
            approvalPct = 76,
            objectiveAr = obj,
            directiveAr = directive,
            pressureLevelAr = if (personality == PresidentPersonality.IMPATIENT) "مرتفع جداً" else if (club.reputation >= 85) "عالٍ" else "متوسط"
        )
    }

    fun buildInitialUnion(club: Club): SquadUnionState {
        val captain = club.starters.maxByOrNull { it.overall + (it.age / 5) } ?: club.squad.firstOrNull()
        val power = (52 + (club.reputation - 55) / 2 + (club.squad.count { it.overall >= 82 } * 2)).coerceIn(45, 92)
        return SquadUnionState(
            powerPct = power,
            unityPct = club.chemistry.coerceIn(55, 92),
            satisfactionPct = club.avgMorale.coerceIn(50, 92),
            captainName = captain?.name ?: "القائد",
            strikeRiskPct = if (club.avgMorale < 65) 34 else 10,
            lastOutcomeAr = "النقابة بقيادة ${captain?.name ?: "القائد"} قوية وتفرض احترام غرفة الملابس والراحة قبل المباريات."
        )
    }
}
