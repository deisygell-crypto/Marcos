package com.example.sm27.model

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

enum class PlayerPosition(val code: String, val labelAr: String, val group: PositionGroup) {
    GK("GK", "حارس", PositionGroup.GOALKEEPER),
    CB("CB", "قلب دفاع", PositionGroup.DEFENDER),
    LB("LB", "ظهير أيسر", PositionGroup.DEFENDER),
    RB("RB", "ظهير أيمن", PositionGroup.DEFENDER),
    DM("CDM", "محور دفاعي", PositionGroup.MIDFIELDER),
    CM("CM", "وسط", PositionGroup.MIDFIELDER),
    AM("CAM", "صانع لعب", PositionGroup.MIDFIELDER),
    LW("LW", "جناح أيسر", PositionGroup.ATTACKER),
    RW("RW", "جناح أيمن", PositionGroup.ATTACKER),
    ST("ST", "مهاجم", PositionGroup.ATTACKER)
}

enum class PositionGroup(val labelAr: String) {
    GOALKEEPER("حراس"),
    DEFENDER("مدافعون"),
    MIDFIELDER("وسط"),
    ATTACKER("مهاجمون")
}

data class PitchSlot(
    val x: Float, // 0f left .. 1f right (vertical pitch)
    val y: Float, // 0f opponent goal .. 1f own goal (vertical pitch)
    val roleLabel: String,
    val preferredGroup: PositionGroup
)

enum class FormationType(
    val id: String,
    val label: String,
    val labelAr: String,
    val slots: List<PitchSlot>
) {
    F433(
        id = "4-3-3",
        label = "4-3-3",
        labelAr = "4-3-3 هجومي",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.15f, 0.72f, "LB", PositionGroup.DEFENDER),
            PitchSlot(0.37f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.63f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.85f, 0.72f, "RB", PositionGroup.DEFENDER),
            PitchSlot(0.50f, 0.56f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.28f, 0.44f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.72f, 0.44f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.18f, 0.23f, "LW", PositionGroup.ATTACKER),
            PitchSlot(0.50f, 0.16f, "ST", PositionGroup.ATTACKER),
            PitchSlot(0.82f, 0.23f, "RW", PositionGroup.ATTACKER)
        )
    ),
    F4231(
        id = "4-2-3-1",
        label = "4-2-3-1",
        labelAr = "4-2-3-1 متوازن",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.15f, 0.73f, "LB", PositionGroup.DEFENDER),
            PitchSlot(0.37f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.63f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.85f, 0.73f, "RB", PositionGroup.DEFENDER),
            PitchSlot(0.36f, 0.56f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.64f, 0.56f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.18f, 0.36f, "LW", PositionGroup.ATTACKER),
            PitchSlot(0.50f, 0.34f, "CAM", PositionGroup.MIDFIELDER),
            PitchSlot(0.82f, 0.36f, "RW", PositionGroup.ATTACKER),
            PitchSlot(0.50f, 0.15f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F442(
        id = "4-4-2",
        label = "4-4-2",
        labelAr = "4-4-2 كلاسيكي",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.15f, 0.72f, "LB", PositionGroup.DEFENDER),
            PitchSlot(0.37f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.63f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.85f, 0.72f, "RB", PositionGroup.DEFENDER),
            PitchSlot(0.16f, 0.48f, "LM", PositionGroup.MIDFIELDER),
            PitchSlot(0.38f, 0.50f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.62f, 0.50f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.84f, 0.48f, "RM", PositionGroup.MIDFIELDER),
            PitchSlot(0.35f, 0.20f, "ST", PositionGroup.ATTACKER),
            PitchSlot(0.65f, 0.20f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F352(
        id = "3-5-2",
        label = "3-5-2",
        labelAr = "3-5-2 أجنحة",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.26f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.50f, 0.78f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.74f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.12f, 0.52f, "LWB", PositionGroup.DEFENDER),
            PitchSlot(0.34f, 0.54f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.50f, 0.42f, "CAM", PositionGroup.MIDFIELDER),
            PitchSlot(0.66f, 0.54f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.88f, 0.52f, "RWB", PositionGroup.DEFENDER),
            PitchSlot(0.35f, 0.20f, "ST", PositionGroup.ATTACKER),
            PitchSlot(0.65f, 0.20f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F532(
        id = "5-3-2",
        label = "5-3-2",
        labelAr = "5-3-2 دفاعي",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.11f, 0.68f, "LWB", PositionGroup.DEFENDER),
            PitchSlot(0.30f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.50f, 0.78f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.70f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.89f, 0.68f, "RWB", PositionGroup.DEFENDER),
            PitchSlot(0.28f, 0.50f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.50f, 0.53f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.72f, 0.50f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.36f, 0.22f, "ST", PositionGroup.ATTACKER),
            PitchSlot(0.64f, 0.22f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F4141(
        id = "4-1-4-1",
        label = "4-1-4-1",
        labelAr = "4-1-4-1 انضباط",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.15f, 0.72f, "LB", PositionGroup.DEFENDER),
            PitchSlot(0.37f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.63f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.85f, 0.72f, "RB", PositionGroup.DEFENDER),
            PitchSlot(0.50f, 0.59f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.15f, 0.42f, "LM", PositionGroup.MIDFIELDER),
            PitchSlot(0.38f, 0.44f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.62f, 0.44f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.85f, 0.42f, "RM", PositionGroup.MIDFIELDER),
            PitchSlot(0.50f, 0.16f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F4312(
        id = "4-3-1-2",
        label = "4-3-1-2",
        labelAr = "4-3-1-2 ماسة",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.15f, 0.72f, "LB", PositionGroup.DEFENDER),
            PitchSlot(0.37f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.63f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.85f, 0.72f, "RB", PositionGroup.DEFENDER),
            PitchSlot(0.50f, 0.59f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.28f, 0.47f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.72f, 0.47f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.50f, 0.34f, "CAM", PositionGroup.MIDFIELDER),
            PitchSlot(0.35f, 0.17f, "ST", PositionGroup.ATTACKER),
            PitchSlot(0.65f, 0.17f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F343(
        id = "3-4-3",
        label = "3-4-3",
        labelAr = "3-4-3 هجوم كاسح",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.26f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.50f, 0.78f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.74f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.12f, 0.50f, "LWB", PositionGroup.DEFENDER),
            PitchSlot(0.38f, 0.52f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.62f, 0.52f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.88f, 0.50f, "RWB", PositionGroup.DEFENDER),
            PitchSlot(0.20f, 0.23f, "LW", PositionGroup.ATTACKER),
            PitchSlot(0.50f, 0.16f, "ST", PositionGroup.ATTACKER),
            PitchSlot(0.80f, 0.23f, "RW", PositionGroup.ATTACKER)
        )
    ),
    F4222(
        id = "4-2-2-2",
        label = "4-2-2-2",
        labelAr = "4-2-2-2 ريد بُل",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.15f, 0.72f, "LB", PositionGroup.DEFENDER),
            PitchSlot(0.37f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.63f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.85f, 0.72f, "RB", PositionGroup.DEFENDER),
            PitchSlot(0.35f, 0.56f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.65f, 0.56f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.24f, 0.36f, "CAM", PositionGroup.MIDFIELDER),
            PitchSlot(0.76f, 0.36f, "CAM", PositionGroup.MIDFIELDER),
            PitchSlot(0.36f, 0.17f, "ST", PositionGroup.ATTACKER),
            PitchSlot(0.64f, 0.17f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F451(
        id = "4-5-1",
        label = "4-5-1",
        labelAr = "4-5-1 تكتّل وسط",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.15f, 0.73f, "LB", PositionGroup.DEFENDER),
            PitchSlot(0.37f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.63f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.85f, 0.73f, "RB", PositionGroup.DEFENDER),
            PitchSlot(0.14f, 0.48f, "LM", PositionGroup.MIDFIELDER),
            PitchSlot(0.32f, 0.52f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.50f, 0.47f, "CAM", PositionGroup.MIDFIELDER),
            PitchSlot(0.68f, 0.52f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.86f, 0.48f, "RM", PositionGroup.MIDFIELDER),
            PitchSlot(0.50f, 0.17f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F3421(
        id = "3-4-2-1",
        label = "3-4-2-1",
        labelAr = "3-4-2-1 أنصاف مساحات",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.26f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.50f, 0.78f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.74f, 0.75f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.12f, 0.52f, "LWB", PositionGroup.DEFENDER),
            PitchSlot(0.38f, 0.54f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.62f, 0.54f, "CDM", PositionGroup.MIDFIELDER),
            PitchSlot(0.88f, 0.52f, "RWB", PositionGroup.DEFENDER),
            PitchSlot(0.32f, 0.33f, "CAM", PositionGroup.MIDFIELDER),
            PitchSlot(0.68f, 0.33f, "CAM", PositionGroup.MIDFIELDER),
            PitchSlot(0.50f, 0.15f, "ST", PositionGroup.ATTACKER)
        )
    ),
    F523(
        id = "5-2-3",
        label = "5-2-3",
        labelAr = "5-2-3 تحوّلات",
        slots = listOf(
            PitchSlot(0.50f, 0.90f, "GK", PositionGroup.GOALKEEPER),
            PitchSlot(0.11f, 0.67f, "LWB", PositionGroup.DEFENDER),
            PitchSlot(0.30f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.50f, 0.78f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.70f, 0.76f, "CB", PositionGroup.DEFENDER),
            PitchSlot(0.89f, 0.67f, "RWB", PositionGroup.DEFENDER),
            PitchSlot(0.38f, 0.52f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.62f, 0.52f, "CM", PositionGroup.MIDFIELDER),
            PitchSlot(0.20f, 0.23f, "LW", PositionGroup.ATTACKER),
            PitchSlot(0.50f, 0.16f, "ST", PositionGroup.ATTACKER),
            PitchSlot(0.80f, 0.23f, "RW", PositionGroup.ATTACKER)
        )
    );

    companion object {
        fun fromId(id: String): FormationType = entries.firstOrNull { it.id == id } ?: F433
    }
}

enum class Mentality(val labelAr: String, val attackMod: Float, val defenseMod: Float, val pressBias: Float) {
    DEFENSIVE("دفاعي مرتد", 0.88f, 1.15f, -0.06f),
    BALANCED("متوازن", 1.00f, 1.00f, 0.0f),
    POSSESSION("استحواذ", 1.06f, 1.02f, 0.04f),
    ATTACKING("هجوم شامل", 1.16f, 0.86f, 0.10f)
}

enum class BuildUpStyle(val labelAr: String, val passBonus: Float, val directBonus: Float) {
    SHORT("قصير من الخلف", 0.08f, -0.03f),
    MIXED("متوازن", 0.02f, 0.02f),
    DIRECT("مباشر وسريع", -0.04f, 0.09f)
}

enum class PressingStyle(val labelAr: String, val pressHeight: Float, val staminaDrain: Float) {
    LOW("منخفض", 0.0f, 0.85f),
    NORMAL("متوسط", 0.06f, 1.00f),
    HIGH("ضغط عالٍ", 0.14f, 1.25f)
}

enum class TempoStyle(val labelAr: String, val shotRateMod: Float, val staminaDrain: Float) {
    SLOW("هادئ ومنظم", 0.90f, 0.88f),
    NORMAL("متوسط", 1.00f, 1.00f),
    FAST("سريع جداً", 1.16f, 1.18f)
}

enum class PitchWidth(val labelAr: String, val xSpread: Float) {
    NARROW("ضيق", 0.84f),
    BALANCED("متوازن", 1.00f),
    WIDE("واسع", 1.12f)
}

enum class AttackFocus(val labelAr: String) {
    BALANCED("متوازن"),
    LEFT("الجناح الأيسر"),
    CENTER("العمق"),
    RIGHT("الجناح الأيمن")
}

data class TacticsConfig(
    val formation: FormationType = FormationType.F433,
    val mentality: Mentality = Mentality.BALANCED,
    val buildUp: BuildUpStyle = BuildUpStyle.MIXED,
    val pressing: PressingStyle = PressingStyle.NORMAL,
    val tempo: TempoStyle = TempoStyle.NORMAL,
    val width: PitchWidth = PitchWidth.BALANCED,
    val attackFocus: AttackFocus = AttackFocus.BALANCED,
    val lineHeight: DefensiveLineHeight = DefensiveLineHeight.NORMAL,
    val tackling: TacklingIntensity = TacklingIntensity.BALANCED,
    val attackApproach: AttackApproach = AttackApproach.WORK_INTO_BOX,
    val presetNameAr: String? = null,
    val ideaNotesAr: String = "",
    val offsideTrap: Boolean = false,
    val counterAttack: Boolean = false,
    val playOutFromBack: Boolean = true,
    val customSlots: Map<Int, PitchSlot> = emptyMap(),
    val runArrows: List<RunArrow> = emptyList()
) {
    fun slotFor(index: Int): PitchSlot =
        customSlots[index] ?: formation.slots.getOrElse(index) { formation.slots.last() }
}

data class Player(
    val id: String,
    val name: String,
    val shirtNumber: Int,
    val position: PlayerPosition,
    val age: Int,
    val overall: Int,
    val potential: Int,
    val pace: Int,
    val shooting: Int,
    val passing: Int,
    val dribbling: Int,
    val defending: Int,
    val physical: Int,
    val stamina: Int = 96,
    val morale: Int = 82,
    val valueM: Float,
    val wageK: Int,
    val seasonGoals: Int = 0,
    val seasonAssists: Int = 0,
    val seasonApps: Int = 0,
    val clubId: String,
    val nationality: String = "دولي",
    val countryCode: String = "INT",
    val faceSeed: Int = 0,
    val injuredWeeks: Int = 0,
    val injuredDays: Int = 0,
    val injuryReason: String = "",
    val devProgress: Int = 0, // 0..99, rolls over into +1 OVR up to 100 until age 33!
    val squadTier: SquadTier = SquadTier.FIRST_TEAM,
    val contractYears: Int = 3,
    val releaseClauseM: Float = 0f,
    val isOnLoan: Boolean = false,
    val loanFromClubId: String? = null,
    val contractMood: Int = 0, // -1 stalling/unhappy, 0 neutral, +1 happy
    val stallingDemandWageK: Int = 0,
    val preContractClubId: String? = null,
    val tacticalRole: PlayerRole = PlayerRole.DEFAULT,
    val instruction: PlayerInstruction = PlayerInstruction.BALANCED
) {
    val isInjured: Boolean get() = injuredDays > 0
    val isReadyForMatch: Boolean get() = !isInjured && stamina >= 68
    val canDevelop: Boolean get() = age < 33 && overall < 100
    val effectiveReleaseClauseM: Float
        get() = if (releaseClauseM > 0f) releaseClauseM else ((valueM * (1.85f + if (age <= 24) 0.45f else 0.1f)) * 10f).roundToInt() / 10f
}

data class Club(
    val id: String,
    val nameAr: String,
    val shortCode: String,
    val leagueName: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val budgetM: Float,
    val reputation: Int,
    val stadiumName: String,
    val stadiumLevel: Int = 1,
    val trainingLevel: Int = 1,
    val academyLevel: Int = 1,
    val medicalLevel: Int = 1,
    val scoutingLevel: Int = 1,
    val sponsorLevel: Int = 1,
    val leagueId: String = "epl",
    val countryCode: String = "ENG",
    val managerNameAr: String = "",
    val honors: ClubHonors = ClubHonors(),
    val tactics: TacticsConfig = TacticsConfig(),
    val squad: List<Player>,
    val academyU21: List<Player> = emptyList(),
    val academyU19: List<Player> = emptyList(),
    val startingIds: List<String> // Always 11 IDs matching FormationType.slots order
) {
    val primaryColor: Color get() = Color(primaryColorHex)
    val secondaryColor: Color get() = Color(secondaryColorHex)

    val starters: List<Player>
        get() = startingIds.mapNotNull { id -> squad.firstOrNull { it.id == id } }.ifEmpty { squad.take(11) }

    val bench: List<Player>
        get() = squad.filter { p -> p.id !in startingIds }

    val attackRating: Int
        get() {
            val atk = starters.filter { it.position.group == PositionGroup.ATTACKER }
            if (atk.isEmpty()) return averageOvr
            return atk.map { it.overall }.average().roundToInt()
        }

    val midfieldRating: Int
        get() {
            val mid = starters.filter { it.position.group == PositionGroup.MIDFIELDER }
            if (mid.isEmpty()) return averageOvr
            return mid.map { it.overall }.average().roundToInt()
        }

    val defenseRating: Int
        get() {
            val def = starters.filter {
                it.position.group == PositionGroup.DEFENDER || it.position.group == PositionGroup.GOALKEEPER
            }
            if (def.isEmpty()) return averageOvr
            return def.map { it.overall }.average().roundToInt()
        }

    val averageOvr: Int
        get() = if (starters.isEmpty()) 75 else starters.map { it.overall }.average().roundToInt()

    val chemistry: Int
        get() {
            val slots = tactics.formation.slots
            var matched = 0
            starters.forEachIndexed { idx, player ->
                val slot = slots.getOrNull(idx) ?: return@forEachIndexed
                if (player.position.group == slot.preferredGroup) matched += 9
                else if (player.position.group == PositionGroup.MIDFIELDER && slot.preferredGroup == PositionGroup.ATTACKER) matched += 5
                else if (player.position.group == PositionGroup.ATTACKER && slot.preferredGroup == PositionGroup.MIDFIELDER) matched += 5
                else matched += 2
            }
            return matched.coerceIn(42, 99)
        }

    val avgMorale: Int
        get() = if (squad.isEmpty()) 80 else squad.map { it.morale }.average().roundToInt()
}

data class Fixture(
    val id: String,
    val matchday: Int,
    val homeClubId: String,
    val awayClubId: String,
    val played: Boolean = false,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val leagueId: String = "epl"
)

data class LeagueEntry(
    val clubId: String,
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val form: List<String> = emptyList() // "W", "D", "L"
) {
    val points: Int get() = won * 3 + drawn
    val goalDiff: Int get() = goalsFor - goalsAgainst
}

data class TrophyRecord(
    val season: String,
    val titleAr: String,
    val clubNameAr: String,
    val points: Int
)

data class CareerState(
    val managerName: String,
    val userClubId: String,
    val seasonLabel: String = "2026/27",
    val currentMatchday: Int = 1,
    val totalMatchdays: Int = 10,
    val clubs: List<Club>,
    val fixtures: List<Fixture>,
    val table: List<LeagueEntry>,
    val trophies: List<TrophyRecord> = emptyList(),
    val matchSpeedMultiplier: Int = 2,
    val freeAgents: List<Player> = emptyList(),
    val cupFixtures: List<CupFixture> = emptyList(),
    val nationalTeams: List<NationalTeam> = emptyList(),
    val managerStats: ManagerStats = ManagerStats(),
    val dayNumber: Int = 1,
    val lastTrainingNote: String = "اختر الحصة التدريبية اليومية أو يوم راحة واستشفاء للاعبين.",
    val boardConfidence: Int = 78,
    val managerSalaryK: Int = 85,
    val managerContractYears: Int = 3,
    val isSacked: Boolean = false,
    val incomingOffers: List<IncomingOffer> = emptyList(),
    val jobOffers: List<JobOffer> = emptyList(),
    val newsFeed: List<NewsItem> = emptyList(),
    val autoSkipGoalReplay: Boolean = false,
    val autoSkipVarReplay: Boolean = false,
    val activeSaveSlot: Int = 1,
    val savedTactics: List<SavedTactic> = emptyList(),
    val clubPresident: ClubPresident? = null,
    val squadUnion: SquadUnionState? = null,
    val daysUntilNextMatch: Int = 3,
    val dataVersion: Int = 5
) {
    val userClub: Club
        get() = clubs.firstOrNull { it.id == userClubId } ?: clubs.first()

    val effectivePresident: ClubPresident
        get() = clubPresident ?: PresidencyCatalog.buildForClub(userClub)

    val effectiveUnion: SquadUnionState
        get() = squadUnion ?: PresidencyCatalog.buildInitialUnion(userClub)

    val userLeagueId: String
        get() = userClub.leagueId

    val transferWindow: TransferWindow
        get() = TransferWindow.forMatchday(currentMatchday)

    val isSeasonFinished: Boolean
        get() = currentMatchday > totalMatchdays

    val nextUserFixture: Fixture?
        get() = fixtures.firstOrNull {
            !it.played && it.matchday == currentMatchday &&
                it.leagueId == userLeagueId &&
                (it.homeClubId == userClubId || it.awayClubId == userClubId)
        }

    fun nextUserCupFixture(competition: CompetitionType? = null): CupFixture? =
        cupFixtures.firstOrNull {
            !it.played &&
                (competition == null || it.competition == competition) &&
                (it.homeClubId == userClubId || it.awayClubId == userClubId)
        }

    fun clubById(id: String): Club? = clubs.firstOrNull { it.id == id }

    fun clubsInLeague(leagueId: String): List<Club> = clubs.filter { it.leagueId == leagueId }

    fun sortedTable(leagueId: String = userLeagueId): List<LeagueEntry> {
        val ids = clubsInLeague(leagueId).map { it.id }.toSet()
        return table.filter { it.clubId in ids }.sortedWith(
            compareByDescending<LeagueEntry> { it.points }
                .thenByDescending { it.goalDiff }
                .thenByDescending { it.goalsFor }
        )
    }

    fun userPosition(): Int =
        sortedTable(userLeagueId).indexOfFirst { it.clubId == userClubId }.let { if (it < 0) 1 else it + 1 }
}
