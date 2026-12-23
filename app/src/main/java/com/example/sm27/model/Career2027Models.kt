package com.example.sm27.model

/**
 * Individual tactical player roles giving real match-engine bonuses and displayed on the tactics board.
 */
enum class PlayerRole(
    val code: String,
    val labelAr: String,
    val descAr: String,
    val group: PositionGroup?,
    val passBonus: Float = 0f,
    val shotBonus: Float = 0f,
    val defBonus: Float = 0f,
    val pressBonus: Float = 0f
) {
    DEFAULT("AUTO", "تلقائي", "الدور الأساسي حسب مركز اللاعب", null),
    SWEEPER_GK("SK", "حارس متقدم", "يساعد في البناء ويقطع الكرات خلف الدفاع", PositionGroup.GOALKEEPER, passBonus = 0.03f, defBonus = 0.03f),
    SHOT_STOPPER("GK+", "حارس تقليدي", "تركيز كامل على التصديات داخل المرمى", PositionGroup.GOALKEEPER, defBonus = 0.05f),
    BALL_PLAYING_CB("BPD", "مدافع بناء لعب", "تمريرات طويلة وذكية من الخط الخلفي", PositionGroup.DEFENDER, passBonus = 0.04f, defBonus = 0.02f),
    STOPPER_CB("STP", "مدافع شرس", "يهاجم الكرة مبكراً ويفوز بالالتحامات", PositionGroup.DEFENDER, defBonus = 0.05f, pressBonus = 0.04f),
    WINGBACK("WB", "ظهير طائر", "انطلاقات متواصلة وصناعة عرضيات خطيرة", PositionGroup.DEFENDER, passBonus = 0.03f, shotBonus = 0.02f),
    INVERTED_FB("IFB", "ظهير مقلوب", "يتحول إلى لاعب وسط إضافي أثناء الاستحواذ", PositionGroup.DEFENDER, passBonus = 0.05f, defBonus = 0.02f),
    ANCHOR("ANC", "محور ارتكاز", "درع ثابت أمام قلبي الدفاع", PositionGroup.MIDFIELDER, defBonus = 0.06f, pressBonus = 0.02f),
    PLAYMAKER("DLP", "مايسترو", "يتحكم بإيقاع اللعب والتمريرات القاتلة", PositionGroup.MIDFIELDER, passBonus = 0.07f),
    BOX_TO_BOX("B2B", "بوكس تو بوكس", "جهد مزدوج في الهجوم والدفاع طوال 90 دقيقة", PositionGroup.MIDFIELDER, passBonus = 0.03f, shotBonus = 0.03f, defBonus = 0.03f, pressBonus = 0.04f),
    SHADOW_ST("SS", "مهاجم متأخر", "يقتحم منطقة الجزاء ويسدد من الخلف", PositionGroup.MIDFIELDER, shotBonus = 0.06f),
    INSIDE_FWD("IF", "جناح داخلي", "يدخل للعمق للتسديد بالقدم المعاكسة", PositionGroup.ATTACKER, shotBonus = 0.06f, passBonus = 0.01f),
    WINGER("W", "جناح تقليدي", "يلتزم بالخط الجانبي ويرسل عرضيات متقنة", PositionGroup.ATTACKER, passBonus = 0.05f),
    FALSE_NINE("F9", "مهاجم وهمي", "ينزل للوسط لسحب الدفاع وصناعة المساحات", PositionGroup.ATTACKER, passBonus = 0.06f, shotBonus = 0.02f),
    POACHER("PCH", "قناص الصندوق", "إنهاء حاسم للفرص داخل منطقة الجزاء", PositionGroup.ATTACKER, shotBonus = 0.08f);

    companion object {
        fun forGroup(group: PositionGroup): List<PlayerRole> =
            entries.filter { it.group == null || it.group == group }
    }
}

enum class OfferType(val labelAr: String) {
    TRANSFER_BID("عرض شراء مباشر"),
    RELEASE_CLAUSE("تفعيل الشرط الجزائي"),
    LOAN_BID("عرض إعارة لموسم"),
    TAP_UP_WARNING("تفاوض سري (عقد مجاني)")
}

/**
 * Incoming offer from an AI club targeting one of the user's players.
 */
data class IncomingOffer(
    val id: String,
    val playerId: String,
    val playerName: String,
    val fromClubId: String,
    val fromClubName: String,
    val type: OfferType,
    val feeM: Float,
    val wageOfferK: Int = 0,
    val expiresMatchday: Int
)

/**
 * Manager job offer sent by another club (headhunting or after sacking).
 */
data class JobOffer(
    val id: String,
    val clubId: String,
    val clubNameAr: String,
    val leagueNameAr: String,
    val reputation: Int,
    val budgetM: Float,
    val salaryK: Int,
    val contractYears: Int,
    val objectiveAr: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long
)

enum class NewsCategory(val labelAr: String, val accentHex: Long) {
    MANAGER("مدربون وإقالات", 0xFFFB923C),
    TRANSFER("انتقالات وعقود", 0xFF10E88A),
    JOB_OFFER("عرض توظيف", 0xFFF5C542),
    BOARD("مجلس الإدارة", 0xFF38BDF8),
    MATCH("مباريات وVAR", 0xFF60A5FA)
}

data class NewsItem(
    val id: String,
    val dayNumber: Int,
    val matchday: Int,
    val category: NewsCategory,
    val headlineAr: String,
    val bodyAr: String
)

/**
 * Metadata for multi-slot Room save games so players can save/load anytime.
 */
data class SaveSlotMeta(
    val slotId: Int,
    val slotName: String,
    val managerName: String,
    val clubNameAr: String,
    val seasonLabel: String,
    val matchday: Int,
    val dayNumber: Int,
    val updatedAt: Long,
    val isEmpty: Boolean = false
)

/**
 * Realistic manager roster name pool for AI club appointments and sackings.
 */
object CoachCatalog {
    val coachPool = listOf(
        "ألفارو مارتينيز", "لوكا فيراري", "توماس كراوس", "جوليان ريتشاردز", "ماركو سيلفا",
        "كريم الحسيني", "طارق بن ناصر", "راضي شنيشل", "أحمد حسام", "مصطفى كامل",
        "إبراهيم أوزدمير", "يوسف العتيبي", "سامي الأحمد", "هشام الزعبي", "دانييل مورينو",
        "ماتيو كونتي", "أوليفر شميت", "هنريك لارسون", "أندريه سانتوس", "خوان غارسيا",
        "لوران بلانكو", "روبرتو ماركو", "كلاوديو بيلوتّي", "فابيو رومانو", "ستيفان فالكو"
    )

    fun initialCoachFor(clubId: String): String {
        val idx = kotlin.math.abs(clubId.hashCode()) % coachPool.size
        return coachPool[idx]
    }

    fun replacementCoach(exclude: String): String =
        coachPool.filterNot { it == exclude }.random()
}
