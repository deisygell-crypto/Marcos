package com.example.sm27.engine

import com.example.sm27.model.AttackFocus
import com.example.sm27.model.Club
import com.example.sm27.model.CompetitionType
import com.example.sm27.model.Fixture
import com.example.sm27.model.Player
import com.example.sm27.model.PositionGroup
import com.example.sm27.model.RunArrow
import com.example.sm27.model.RunArrowKind
import com.example.sm27.model.TacticsConfig
import com.example.sm27.model.TeamTalkOption
import com.example.sm27.model.TouchlineShout
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

enum class MatchEventType {
    KICKOFF, HALF_TIME, GOAL, GOAL_DISALLOWED, VAR_CHECK, PENALTY, SHOT_SAVED, SHOT_WIDE, WOODWORK, CORNER, YELLOW_CARD, SUB, TACTIC, SHOUT, FULL_TIME
}

enum class VarIncidentKind(val titleAr: String) {
    OFFSIDE_GOAL("مراجعة تسلل على الهدف"),
    FOUL_BUILDUP("مراجعة خطأ في بناء الهجمة"),
    PENALTY_BOX("مراجعة ركلة جزاء محتملة")
}

data class VarCheckState(
    val incident: VarIncidentKind,
    val isHome: Boolean,
    val minute: Int,
    val playerName: String,
    val assisterName: String? = null,
    val shooterId: String? = null,
    val assisterId: String? = null,
    val offsideLineX: Float = 0.80f,
    val decisionConfirmed: Boolean = false,
    val decisionTextAr: String = "جارٍ التحقق من اللقطة عبر تقنية VAR...",
    val overturnsGoal: Boolean = false,
    val awardsPenalty: Boolean = false
)

data class MatchEvent(
    val id: Int,
    val minute: Int,
    val type: MatchEventType,
    val isHome: Boolean,
    val textAr: String
)

data class PlayerToken(
    val playerId: String,
    val shirtNumber: Int,
    val shortName: String,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val stamina: Float,
    val isGk: Boolean,
    val faceSeed: Int = 0,
    val countryCode: String = "INT"
)

data class LiveMatchState(
    val fixtureId: String,
    val competition: CompetitionType = CompetitionType.LEAGUE,
    val roundLabelAr: String = "",
    val homeClubId: String,
    val awayClubId: String,
    val homeClubName: String,
    val awayClubName: String,
    val homePrimaryHex: Long,
    val homeSecondaryHex: Long,
    val awayPrimaryHex: Long,
    val awaySecondaryHex: Long,
    val minute: Int = 0,
    val isPaused: Boolean = false,
    val isHalfTime: Boolean = false,
    val halfTimeDone: Boolean = false,
    val selectedTeamTalk: TeamTalkOption? = null,
    val secondHalfAttackBoost: Float = 1f,
    val secondHalfDefenseBoost: Float = 1f,
    val isFinished: Boolean = false,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val homePossessionTicks: Int = 1,
    val awayPossessionTicks: Int = 1,
    val homeShots: Int = 0,
    val awayShots: Int = 0,
    val homeOnTarget: Int = 0,
    val awayOnTarget: Int = 0,
    val homeXg: Float = 0f,
    val awayXg: Float = 0f,
    val homeCorners: Int = 0,
    val awayCorners: Int = 0,
    val homeFouls: Int = 0,
    val awayFouls: Int = 0,
    val homeYellow: Int = 0,
    val awayYellow: Int = 0,
    val homePasses: Int = 0,
    val awayPasses: Int = 0,
    val ballX: Float = 0.50f,
    val ballY: Float = 0.50f,
    val ballHeight: Float = 0f,
    val homeHasBall: Boolean = true,
    val homeTokens: List<PlayerToken> = emptyList(),
    val awayTokens: List<PlayerToken> = emptyList(),
    val homeLineupIds: List<String> = emptyList(),
    val awayLineupIds: List<String> = emptyList(),
    val homeTactics: TacticsConfig = TacticsConfig(),
    val awayTactics: TacticsConfig = TacticsConfig(),
    val homeSubsUsed: Int = 0,
    val awaySubsUsed: Int = 0,
    val activeShout: TouchlineShout? = null,
    val shoutMinutesLeft: Int = 0,
    val penaltyNote: String? = null,
    val events: List<MatchEvent> = emptyList(),
    val goalBanner: String? = null,
    val goalBannerIsHome: Boolean = true,
    val goalReplayText: String? = null,
    val activeVar: VarCheckState? = null,
    val homeScorers: Map<String, Int> = emptyMap(),
    val awayScorers: Map<String, Int> = emptyMap(),
    val homeAssists: Map<String, Int> = emptyMap(),
    val awayAssists: Map<String, Int> = emptyMap(),
    val motmName: String = ""
) {
    val homePossessionPct: Int
        get() = ((homePossessionTicks.toFloat() / (homePossessionTicks + awayPossessionTicks).coerceAtLeast(1)) * 100f)
            .roundToInt().coerceIn(22, 78)
    val awayPossessionPct: Int get() = 100 - homePossessionPct
}

data class QuickSimResult(
    val fixture: Fixture,
    val homeScorerIds: List<String>,
    val homeAssistIds: List<String>,
    val awayScorerIds: List<String>,
    val awayAssistIds: List<String>
)

object MatchEngine {

    fun createInitialState(
        fixtureId: String,
        home: Club,
        away: Club,
        competition: CompetitionType = CompetitionType.LEAGUE,
        roundLabelAr: String = ""
    ): LiveMatchState {
        val homeLineup = home.starters.take(11)
        val awayLineup = away.starters.take(11)
        val homeTokens = buildTokens(homeLineup, home.tactics, isHome = true, ballX = 0.5f, homeHasBall = true, drainFactor = 0f)
        val awayTokens = buildTokens(awayLineup, away.tactics, isHome = false, ballX = 0.5f, homeHasBall = true, drainFactor = 0f)
        val compLabel = if (roundLabelAr.isNotBlank()) "${competition.labelAr} • $roundLabelAr" else competition.labelAr
        return LiveMatchState(
            fixtureId = fixtureId,
            competition = competition,
            roundLabelAr = roundLabelAr,
            homeClubId = home.id,
            awayClubId = away.id,
            homeClubName = home.nameAr,
            awayClubName = away.nameAr,
            homePrimaryHex = home.primaryColorHex,
            homeSecondaryHex = home.secondaryColorHex,
            awayPrimaryHex = away.primaryColorHex,
            awaySecondaryHex = away.secondaryColorHex,
            homeTokens = homeTokens,
            awayTokens = awayTokens,
            homeLineupIds = homeLineup.map { it.id },
            awayLineupIds = awayLineup.map { it.id },
            homeTactics = home.tactics,
            awayTactics = away.tactics,
            events = listOf(
                MatchEvent(
                    id = 1,
                    minute = 0,
                    type = MatchEventType.KICKOFF,
                    isHome = true,
                    textAr = "[$compLabel] صافرة البداية! ${home.nameAr} × ${away.nameAr} على ملعب ${home.stadiumName}."
                )
            )
        )
    }

    private fun formationToHorizontal(
        slotX: Float,
        slotY: Float,
        isHome: Boolean,
        tactics: TacticsConfig,
        ballX: Float,
        inPossession: Boolean,
        arrows: List<RunArrow>
    ): Pair<Float, Float> {
        val pressShift = (tactics.pressing.pressHeight + tactics.mentality.pressBias + tactics.lineHeight.yShift) * 0.14f
        val possessionShift = if (inPossession) 0.08f else -0.05f
        val ballFollow = (ballX - 0.5f) * (if (slotY > 0.8f) 0.10f else 0.40f)

        // Apply custom drawn run arrows directly to nearby player slots when in possession/pressing
        var arrowDx = 0f
        var arrowDy = 0f
        arrows.forEach { arrow ->
            val d = hypot(arrow.fromX - slotX, arrow.fromY - slotY)
            val applies = when (arrow.kind) {
                RunArrowKind.ATTACK_RUN, RunArrowKind.PASS_LANE -> inPossession
                RunArrowKind.PRESS_TRAP -> !inPossession
            }
            if (applies && d < 0.18f) {
                arrowDx += (arrow.toX - arrow.fromX) * 0.55f
                arrowDy += (arrow.toY - arrow.fromY) * 0.55f
            }
        }
        val adjSlotX = (slotX + arrowDx).coerceIn(0.06f, 0.94f)
        val adjSlotY = (slotY + arrowDy).coerceIn(0.08f, 0.92f)

        val spreadY = (adjSlotX - 0.5f) * tactics.width.xSpread
        val baseY = (0.5f + spreadY).coerceIn(0.08f, 0.92f)
        val attackTiltY = when (tactics.attackFocus) {
            AttackFocus.LEFT -> -0.04f
            AttackFocus.RIGHT -> 0.04f
            AttackFocus.CENTER -> (0.5f - baseY) * 0.15f
            AttackFocus.BALANCED -> 0f
        }

        val finalX = if (isHome) {
            val rawX = 1f - adjSlotY
            val shifted = if (slotY > 0.85f) 0.06f else rawX * 0.72f + 0.06f + pressShift + possessionShift + ballFollow
            shifted.coerceIn(0.05f, 0.94f)
        } else {
            val rawX = adjSlotY
            val shifted = if (slotY > 0.85f) 0.94f else rawX * 0.72f + 0.22f - pressShift - possessionShift + ballFollow
            shifted.coerceIn(0.06f, 0.95f)
        }
        val finalY = if (slotY > 0.85f) 0.5f else (baseY + attackTiltY).coerceIn(0.08f, 0.92f)
        return finalX to finalY
    }

    private fun buildTokens(
        lineup: List<Player>,
        tactics: TacticsConfig,
        isHome: Boolean,
        ballX: Float,
        homeHasBall: Boolean,
        drainFactor: Float,
        existing: List<PlayerToken> = emptyList()
    ): List<PlayerToken> {
        val inPossession = (isHome == homeHasBall)
        return lineup.mapIndexed { idx, p ->
            val slot = tactics.slotFor(idx)
            val (tx, ty) = formationToHorizontal(
                slot.x, slot.y, isHome, tactics, ballX, inPossession, tactics.runArrows
            )
            val jitterX = if (slot.preferredGroup == PositionGroup.GOALKEEPER) 0f else Random.nextFloat() * 0.04f - 0.02f
            val jitterY = if (slot.preferredGroup == PositionGroup.GOALKEEPER) 0f else Random.nextFloat() * 0.05f - 0.025f
            val prev = existing.firstOrNull { it.playerId == p.id }
            val curStamina = ((prev?.stamina ?: p.stamina.toFloat()) - drainFactor * tactics.pressing.staminaDrain * tactics.tempo.staminaDrain)
                .coerceIn(26f, 100f)
            PlayerToken(
                playerId = p.id,
                shirtNumber = p.shirtNumber,
                shortName = p.name.substringAfterLast(' ').take(10),
                x = prev?.x ?: tx,
                y = prev?.y ?: ty,
                targetX = (tx + jitterX).coerceIn(0.04f, 0.96f),
                targetY = (ty + jitterY).coerceIn(0.06f, 0.94f),
                stamina = curStamina,
                isGk = slot.preferredGroup == PositionGroup.GOALKEEPER,
                faceSeed = p.faceSeed,
                countryCode = p.countryCode
            )
        }
    }

    fun stepMinute(state: LiveMatchState, home: Club, away: Club, userClubId: String): LiveMatchState {
        if (state.isFinished) return state
        val nextMinute = state.minute + 1
        val nextEvents = state.events.toMutableList()
        var eventCounter = (nextEvents.maxOfOrNull { it.id } ?: 0) + 1

        val homeLineup = state.homeLineupIds.mapNotNull { id -> home.squad.firstOrNull { it.id == id } }.ifEmpty { home.starters }.ifEmpty { home.squad.take(11) }
        val awayLineup = state.awayLineupIds.mapNotNull { id -> away.squad.firstOrNull { it.id == id } }.ifEmpty { away.starters }.ifEmpty { away.squad.take(11) }
        if (homeLineup.isEmpty() || awayLineup.isEmpty()) return state.copy(isFinished = true)

        val userIsHome = state.homeClubId == userClubId
        val activeShout = if (state.shoutMinutesLeft > 0) state.activeShout else null
        val talkHomeAtk = if (userIsHome && state.halfTimeDone) state.secondHalfAttackBoost else 1f
        val talkHomeDef = if (userIsHome && state.halfTimeDone) state.secondHalfDefenseBoost else 1f
        val talkAwayAtk = if (!userIsHome && state.halfTimeDone) state.secondHalfAttackBoost else 1f
        val talkAwayDef = if (!userIsHome && state.halfTimeDone) state.secondHalfDefenseBoost else 1f

        val shoutHomeAtk = (if (userIsHome && activeShout != null) activeShout.attackBoost else 1f) * talkHomeAtk
        val shoutHomeDef = (if (userIsHome && activeShout != null) activeShout.defenseBoost else 1f) * talkHomeDef
        val shoutAwayAtk = (if (!userIsHome && activeShout != null) activeShout.attackBoost else 1f) * talkAwayAtk
        val shoutAwayDef = (if (!userIsHome && activeShout != null) activeShout.defenseBoost else 1f) * talkAwayDef
        val shoutHomeTempo = if (userIsHome && activeShout != null) activeShout.tempoBoost else 1f
        val shoutAwayTempo = if (!userIsHome && activeShout != null) activeShout.tempoBoost else 1f

        val homeStaminaMod = if (state.homeTokens.isEmpty()) 1f else (state.homeTokens.map { it.stamina }.average().toFloat() / 100f).coerceIn(0.75f, 1f)
        val awayStaminaMod = if (state.awayTokens.isEmpty()) 1f else (state.awayTokens.map { it.stamina }.average().toFloat() / 100f).coerceIn(0.75f, 1f)

        val homeArrowBonus = (state.homeTactics.runArrows.size * 0.015f).coerceAtMost(0.06f)
        val awayArrowBonus = (state.awayTactics.runArrows.size * 0.015f).coerceAtMost(0.06f)

        val homeRolePass = homeLineup.sumOf { (it.tacticalRole.passBonus + it.instruction.passBonus).toDouble() }.toFloat().coerceIn(-0.08f, 0.22f)
        val awayRolePass = awayLineup.sumOf { (it.tacticalRole.passBonus + it.instruction.passBonus).toDouble() }.toFloat().coerceIn(-0.08f, 0.22f)
        val homeBackBuild = if (state.homeTactics.playOutFromBack) 0.03f else 0f
        val awayBackBuild = if (state.awayTactics.playOutFromBack) 0.03f else 0f
        val homeMid = (homeLineup.map { it.passing * 0.6 + it.overall * 0.4 }.average().toFloat()) *
            (0.92f + state.homeTactics.buildUp.passBonus + homeArrowBonus + homeRolePass + homeBackBuild) * homeStaminaMod * (1f + home.chemistry * 0.0008f) + 2.5f
        val awayMid = (awayLineup.map { it.passing * 0.6 + it.overall * 0.4 }.average().toFloat()) *
            (0.92f + state.awayTactics.buildUp.passBonus + awayArrowBonus + awayRolePass + awayBackBuild) * awayStaminaMod * (1f + away.chemistry * 0.0008f)

        val homePossChance = (homeMid / (homeMid + awayMid)).coerceIn(0.28f, 0.74f)
        val homeHasBall = if (Random.nextFloat() < 0.35f) Random.nextFloat() < homePossChance else state.homeHasBall

        val atkClub = if (homeHasBall) home else away
        val defClub = if (homeHasBall) away else home
        val atkLineup = if (homeHasBall) homeLineup else awayLineup
        val defLineup = if (homeHasBall) awayLineup else homeLineup
        val atkTactics = if (homeHasBall) state.homeTactics else state.awayTactics
        val defTactics = if (homeHasBall) state.awayTactics else state.homeTactics
        val atkShoutMod = if (homeHasBall) shoutHomeAtk else shoutAwayAtk
        val defShoutMod = if (homeHasBall) shoutAwayDef else shoutHomeDef
        val tempoShoutMod = if (homeHasBall) shoutHomeTempo else shoutAwayTempo

        var ballX = state.ballX
        var ballY = state.ballY
        var ballHeight = 0f
        var homeGoals = state.homeGoals
        var awayGoals = state.awayGoals
        var homeShots = state.homeShots
        var awayShots = state.awayShots
        var homeOnTarget = state.homeOnTarget
        var awayOnTarget = state.awayOnTarget
        var homeXg = state.homeXg
        var awayXg = state.awayXg
        var homeCorners = state.homeCorners
        var awayCorners = state.awayCorners
        var homeFouls = state.homeFouls
        var awayFouls = state.awayFouls
        var homeYellow = state.homeYellow
        var awayYellow = state.awayYellow
        var homePasses = state.homePasses
        var awayPasses = state.awayPasses
        var goalBanner: String? = null
        var goalBannerIsHome = true
        var goalReplayText: String? = null
        var activeVar: VarCheckState? = null
        val homeScorers = state.homeScorers.toMutableMap()
        val awayScorers = state.awayScorers.toMutableMap()
        val homeAssists = state.homeAssists.toMutableMap()
        val awayAssists = state.awayAssists.toMutableMap()

        if (homeHasBall) {
            homePasses += Random.nextInt(4, 9)
            ballX = (ballX + Random.nextFloat() * 0.24f - 0.04f + atkTactics.buildUp.directBonus * 0.3f).coerceIn(0.14f, 0.94f)
        } else {
            awayPasses += Random.nextInt(4, 9)
            ballX = (ballX - Random.nextFloat() * 0.24f + 0.04f - atkTactics.buildUp.directBonus * 0.3f).coerceIn(0.06f, 0.86f)
        }
        val wingBonus = if (activeShout == TouchlineShout.USE_WINGS && userIsHome == homeHasBall) {
            if (Random.nextBoolean()) 0.14f else 0.86f
        } else null
        ballY = wingBonus ?: when (atkTactics.attackFocus) {
            AttackFocus.LEFT -> Random.nextFloat() * 0.38f + 0.08f
            AttackFocus.RIGHT -> Random.nextFloat() * 0.38f + 0.54f
            AttackFocus.CENTER -> Random.nextFloat() * 0.36f + 0.32f
            AttackFocus.BALANCED -> Random.nextFloat() * 0.78f + 0.11f
        }
        ballHeight = if (atkTactics.buildUp.directBonus > 0.05f) Random.nextFloat() * 0.7f else Random.nextFloat() * 0.22f

        val inFinalThird = if (homeHasBall) ballX >= 0.72f else ballX <= 0.28f
        val counterBonus = if (atkTactics.counterAttack && atkTactics.buildUp.directBonus >= 0.02f) 1.08f else 1f
        val offsideBonus = if (defTactics.offsideTrap) 1.08f else 1f
        val shotBaseProb = (0.145f * atkTactics.tempo.shotRateMod * atkTactics.attackApproach.shotBonus * tempoShoutMod * counterBonus *
            (atkTactics.mentality.attackMod * atkShoutMod) /
            (defTactics.mentality.defenseMod * defTactics.lineHeight.offsideTrapBonus * offsideBonus * defTactics.tackling.winBallBonus * defShoutMod))
            .coerceIn(0.08f, 0.36f)

        val eventRoll = Random.nextFloat()
        if (inFinalThird && eventRoll < shotBaseProb) {
            val shooter = pickShooter(atkLineup)
            val assister = atkLineup.filter { it.id != shooter.id && it.position.group != PositionGroup.GOALKEEPER }.randomOrNull()
            val gk = defLineup.firstOrNull { it.position.group == PositionGroup.GOALKEEPER } ?: defLineup.first()

            val defenders = defLineup.filter { it.position.group == PositionGroup.DEFENDER }
            val avgDef = if (defenders.isEmpty()) gk.overall.toFloat() else defenders.map { it.defending }.average().toFloat()
            val atkPower = (shooter.shooting * 0.55f + shooter.overall * 0.45f) *
                (1f + shooter.tacticalRole.shotBonus + shooter.instruction.shotBonus) * atkTactics.mentality.attackMod * atkShoutMod
            val defPower = (gk.overall * 0.6f + avgDef * 0.4f) * defTactics.mentality.defenseMod * defShoutMod
            val xgValue = ((0.06f + (atkPower / (atkPower + defPower)) * 0.30f) * (if (Random.nextFloat() < 0.3f) 1.4f else 1f))
                .coerceIn(0.04f, 0.48f)

            ballX = if (homeHasBall) 0.95f else 0.05f
            ballY = 0.50f + (Random.nextFloat() * 0.18f - 0.09f)
            ballHeight = 0.45f

            if (homeHasBall) {
                homeShots++; homeXg += xgValue
            } else {
                awayShots++; awayXg += xgValue
            }

            val outcome = Random.nextFloat()
            val goalProb = (xgValue * 0.98f).coerceIn(0.08f, 0.44f)
            val saveProb = goalProb + 0.34f
            val woodProb = saveProb + 0.07f

            when {
                outcome < goalProb -> {
                    val assistText = if (assister != null && Random.nextFloat() < 0.72f) " بتمريرة من ${assister.name}" else ""
                    val triggerVar = Random.nextFloat() < 0.30f
                    if (triggerVar) {
                        val isDisallowed = Random.nextFloat() < 0.42f
                        val incident = if (Random.nextBoolean()) VarIncidentKind.OFFSIDE_GOAL else VarIncidentKind.FOUL_BUILDUP
                        val lineX = if (homeHasBall) Random.nextFloat() * 0.14f + 0.74f else Random.nextFloat() * 0.14f + 0.12f
                        activeVar = VarCheckState(
                            incident = incident,
                            isHome = homeHasBall,
                            minute = nextMinute,
                            playerName = shooter.name,
                            assisterName = assister?.name,
                            shooterId = shooter.id,
                            assisterId = assister?.id,
                            offsideLineX = lineX,
                            overturnsGoal = isDisallowed,
                            decisionTextAr = if (isDisallowed) "قرار VAR: إلغاء الهدف (${if (incident == VarIncidentKind.OFFSIDE_GOAL) "تسلل واضح" else "خطأ قبل التسجيل"}) ✗"
                            else "قرار VAR: هدف صحيح ومؤكد ✓"
                        )
                        nextEvents.add(
                            0,
                            MatchEvent(
                                id = eventCounter++,
                                minute = nextMinute,
                                type = MatchEventType.VAR_CHECK,
                                isHome = homeHasBall,
                                textAr = "تدخل غرفة VAR! ${incident.titleAr} بعد تسديدة ${shooter.name}..."
                            )
                        )
                    } else {
                        if (homeHasBall) {
                            homeGoals++; homeOnTarget++
                            homeScorers[shooter.id] = (homeScorers[shooter.id] ?: 0) + 1
                            assister?.let { homeAssists[it.id] = (homeAssists[it.id] ?: 0) + 1 }
                        } else {
                            awayGoals++; awayOnTarget++
                            awayScorers[shooter.id] = (awayScorers[shooter.id] ?: 0) + 1
                            assister?.let { awayAssists[it.id] = (awayAssists[it.id] ?: 0) + 1 }
                        }
                        goalBanner = "هدف! ${shooter.name} (${atkClub.nameAr})"
                        goalBannerIsHome = homeHasBall
                        goalReplayText = "إعادة الهدف: تسديدة متقنة من ${shooter.name}$assistText • xG ${((xgValue * 100).roundToInt() / 100f)}"
                        nextEvents.add(
                            0,
                            MatchEvent(
                                id = eventCounter++,
                                minute = nextMinute,
                                type = MatchEventType.GOAL,
                                isHome = homeHasBall,
                                textAr = "جوووووول! ${shooter.name} يسجل لـ ${atkClub.nameAr}$assistText — النتيجة $homeGoals-$awayGoals!"
                            )
                        )
                        ballX = 0.50f; ballY = 0.50f; ballHeight = 0f
                    }
                }

                outcome < saveProb -> {
                    if (homeHasBall) {
                        homeOnTarget++; if (Random.nextFloat() < 0.55f) homeCorners++
                    } else {
                        awayOnTarget++; if (Random.nextFloat() < 0.55f) awayCorners++
                    }
                    nextEvents.add(
                        0,
                        MatchEvent(
                            id = eventCounter++,
                            minute = nextMinute,
                            type = MatchEventType.SHOT_SAVED,
                            isHome = homeHasBall,
                            textAr = "تصدي رائع من ${gk.name} يحرم ${shooter.name} من هدف محقق!"
                        )
                    )
                }

                outcome < woodProb -> {
                    nextEvents.add(
                        0,
                        MatchEvent(
                            id = eventCounter++,
                            minute = nextMinute,
                            type = MatchEventType.WOODWORK,
                            isHome = homeHasBall,
                            textAr = "يا إلهي! تسديدة ${shooter.name} ترتطم بالعارضة لـ ${defClub.nameAr}!"
                        )
                    )
                }

                else -> {
                    if (Random.nextFloat() < 0.35f) {
                        if (homeHasBall) homeCorners++ else awayCorners++
                        nextEvents.add(
                            0,
                            MatchEvent(
                                id = eventCounter++,
                                minute = nextMinute,
                                type = MatchEventType.CORNER,
                                isHome = homeHasBall,
                                textAr = "ركلة ركنية لـ ${atkClub.nameAr} بعد إبعاد دفاعي حاسم."
                            )
                        )
                    } else {
                        nextEvents.add(
                            0,
                            MatchEvent(
                                id = eventCounter++,
                                minute = nextMinute,
                                type = MatchEventType.SHOT_WIDE,
                                isHome = homeHasBall,
                                textAr = "تسديدة خطيرة من ${shooter.name} تمر بجوار القائم بقليل."
                            )
                        )
                    }
                }
            }
        } else if (Random.nextFloat() < (0.045f * defTactics.pressing.staminaDrain * defTactics.tackling.foulMod)) {
            if (homeHasBall) awayFouls++ else homeFouls++
            val boxPenaltyRoll = Random.nextFloat()
            if (inFinalThird && boxPenaltyRoll < 0.24f) {
                val attacker = pickShooter(atkLineup)
                val awarded = Random.nextFloat() < 0.62f
                activeVar = VarCheckState(
                    incident = VarIncidentKind.PENALTY_BOX,
                    isHome = homeHasBall,
                    minute = nextMinute,
                    playerName = attacker.name,
                    shooterId = attacker.id,
                    offsideLineX = if (homeHasBall) 0.88f else 0.12f,
                    awardsPenalty = awarded,
                    decisionTextAr = if (awarded) "قرار VAR: ركلة جزاء مؤكدة لـ ${atkClub.nameAr}! ✓" else "قرار VAR: لا توجد ركلة جزاء — استمرار اللعب."
                )
                nextEvents.add(
                    0,
                    MatchEvent(
                        id = eventCounter++,
                        minute = nextMinute,
                        type = MatchEventType.VAR_CHECK,
                        isHome = homeHasBall,
                        textAr = "تدخل غرفة VAR! فحص سقوط ${attacker.name} داخل منطقة الجزاء..."
                    )
                )
            } else if (Random.nextFloat() < 0.25f) {
                if (homeHasBall) awayYellow++ else homeYellow++
                val offender = defLineup.filter { it.position.group != PositionGroup.GOALKEEPER }.randomOrNull()
                nextEvents.add(
                    0,
                    MatchEvent(
                        id = eventCounter++,
                        minute = nextMinute,
                        type = MatchEventType.YELLOW_CARD,
                        isHome = !homeHasBall,
                        textAr = "بطاقة صفراء على ${offender?.name ?: defClub.nameAr} بعد تدخل تكتيكي قوي."
                    )
                )
            }
        }

        val homeDrain = 0.28f + if (userIsHome && activeShout != null) activeShout.staminaCost else 0f
        val awayDrain = 0.28f + if (!userIsHome && activeShout != null) activeShout.staminaCost else 0f
        val newHomeTokens = buildTokens(homeLineup, state.homeTactics, true, ballX, homeHasBall, homeDrain.coerceAtLeast(0.1f), state.homeTokens)
        val newAwayTokens = buildTokens(awayLineup, state.awayTactics, false, ballX, homeHasBall, awayDrain.coerceAtLeast(0.1f), state.awayTokens)

        val finished = nextMinute >= 90
        var motm = state.motmName
        var penaltyNote = state.penaltyNote
        if (finished) {
            val allScorers = mutableMapOf<String, Int>()
            homeScorers.forEach { (id, g) -> allScorers[id] = g * 3 }
            awayScorers.forEach { (id, g) -> allScorers[id] = g * 3 }
            homeAssists.forEach { (id, a) -> allScorers[id] = (allScorers[id] ?: 0) + a * 2 }
            awayAssists.forEach { (id, a) -> allScorers[id] = (allScorers[id] ?: 0) + a * 2 }
            val topId = allScorers.maxByOrNull { it.value }?.key
            val topPlayer = (homeLineup + awayLineup).firstOrNull { it.id == topId }
                ?: (homeLineup + awayLineup).maxByOrNull { it.overall }
            motm = topPlayer?.name.orEmpty()

            if (state.competition.isKnockout && homeGoals == awayGoals) {
                val pHome = Random.nextInt(3, 6)
                val pAway = if (Random.nextBoolean()) pHome - 1 else pHome + 1
                val winnerName = if (pHome > pAway) home.nameAr else away.nameAr
                penaltyNote = "ركلات الترجيح: $pHome - $pAway ($winnerName)"
                nextEvents.add(
                    0,
                    MatchEvent(
                        id = eventCounter++,
                        minute = 90,
                        type = MatchEventType.FULL_TIME,
                        isHome = pHome > pAway,
                        textAr = "نهاية المباراة بالتعادل! الحسم بركلات الترجيح: $pHome-$pAway لصالح $winnerName!"
                    )
                )
            } else {
                nextEvents.add(
                    0,
                    MatchEvent(
                        id = eventCounter,
                        minute = 90,
                        type = MatchEventType.FULL_TIME,
                        isHome = homeGoals >= awayGoals,
                        textAr = "صافرة النهاية! ${home.nameAr} $homeGoals - $awayGoals ${away.nameAr}."
                    )
                )
            }
        }

        val hitHalfTime = (nextMinute == 45 && !state.halfTimeDone && activeVar == null)
        if (hitHalfTime) {
            nextEvents.add(
                0,
                MatchEvent(
                    id = eventCounter++,
                    minute = 45,
                    type = MatchEventType.HALF_TIME,
                    isHome = true,
                    textAr = "استراحة بين الشوطين! النتيجة: ${home.nameAr} $homeGoals - $awayGoals ${away.nameAr}. ادخل غرفة الملابس للخطاب والتبديلات وتعديل التكتيك!"
                )
            )
        }

        val nextShoutLeft = (state.shoutMinutesLeft - 1).coerceAtLeast(0)
        return state.copy(
            minute = nextMinute.coerceAtMost(90),
            isPaused = state.isPaused || hitHalfTime,
            isHalfTime = hitHalfTime,
            halfTimeDone = state.halfTimeDone || hitHalfTime,
            isFinished = finished,
            homeGoals = homeGoals,
            awayGoals = awayGoals,
            homePossessionTicks = state.homePossessionTicks + if (homeHasBall) 1 else 0,
            awayPossessionTicks = state.awayPossessionTicks + if (!homeHasBall) 1 else 0,
            homeShots = homeShots,
            awayShots = awayShots,
            homeOnTarget = homeOnTarget,
            awayOnTarget = awayOnTarget,
            homeXg = homeXg,
            awayXg = awayXg,
            homeCorners = homeCorners,
            awayCorners = awayCorners,
            homeFouls = homeFouls,
            awayFouls = awayFouls,
            homeYellow = homeYellow,
            awayYellow = awayYellow,
            homePasses = homePasses,
            awayPasses = awayPasses,
            ballX = ballX,
            ballY = ballY,
            ballHeight = ballHeight,
            homeHasBall = homeHasBall,
            homeTokens = newHomeTokens,
            awayTokens = newAwayTokens,
            activeShout = if (nextShoutLeft > 0) activeShout else null,
            shoutMinutesLeft = nextShoutLeft,
            penaltyNote = penaltyNote,
            events = nextEvents.take(40),
            goalBanner = goalBanner,
            goalBannerIsHome = goalBannerIsHome,
            goalReplayText = goalReplayText,
            activeVar = activeVar,
            homeScorers = homeScorers,
            awayScorers = awayScorers,
            homeAssists = homeAssists,
            awayAssists = awayAssists,
            motmName = motm
        )
    }

    /**
     * Applies the manager's half-time locker-room talk and gives stamina/boosts for the 2nd half.
     */
    fun applyTeamTalk(state: LiveMatchState, talk: TeamTalkOption, userIsHome: Boolean): LiveMatchState {
        val nextEvents = state.events.toMutableList()
        val eid = (nextEvents.maxOfOrNull { it.id } ?: 0) + 1
        nextEvents.add(
            0,
            MatchEvent(
                id = eid,
                minute = state.minute,
                type = MatchEventType.SHOUT,
                isHome = userIsHome,
                textAr = "خطاب بين الشوطين (${talk.labelAr}): ${talk.quoteAr}"
            )
        )
        val recover: (PlayerToken) -> PlayerToken = { t ->
            t.copy(stamina = (t.stamina + talk.staminaDelta).coerceIn(30f, 100f))
        }
        return state.copy(
            selectedTeamTalk = talk,
            secondHalfAttackBoost = talk.attackBoost,
            secondHalfDefenseBoost = talk.defenseBoost,
            homeTokens = if (userIsHome) state.homeTokens.map(recover) else state.homeTokens,
            awayTokens = if (!userIsHome) state.awayTokens.map(recover) else state.awayTokens,
            events = nextEvents.take(40)
        )
    }

    /**
     * Resolves an active VAR Room incident (called either after replay or immediately if user skips VAR replay).
     */
    fun resolveVarIncident(state: LiveMatchState, home: Club, away: Club): LiveMatchState {
        val v = state.activeVar ?: return state
        var hGoals = state.homeGoals
        var aGoals = state.awayGoals
        var hOnTarget = state.homeOnTarget
        var aOnTarget = state.awayOnTarget
        val hScorers = state.homeScorers.toMutableMap()
        val aScorers = state.awayScorers.toMutableMap()
        val hAssists = state.homeAssists.toMutableMap()
        val aAssists = state.awayAssists.toMutableMap()
        val events = state.events.toMutableList()
        var eid = (events.maxOfOrNull { it.id } ?: 0) + 1
        var banner: String? = null
        var replayText: String? = null
        var bHome = v.isHome
        val clubName = if (v.isHome) home.nameAr else away.nameAr

        when (v.incident) {
            VarIncidentKind.OFFSIDE_GOAL, VarIncidentKind.FOUL_BUILDUP -> {
                if (v.overturnsGoal) {
                    events.add(0, MatchEvent(eid, v.minute, MatchEventType.GOAL_DISALLOWED, v.isHome, v.decisionTextAr))
                    banner = "VAR: تم إلغاء الهدف!"
                } else {
                    if (v.isHome) {
                        hGoals++; hOnTarget++
                        v.shooterId?.let { hScorers[it] = (hScorers[it] ?: 0) + 1 }
                        v.assisterId?.let { hAssists[it] = (hAssists[it] ?: 0) + 1 }
                    } else {
                        aGoals++; aOnTarget++
                        v.shooterId?.let { aScorers[it] = (aScorers[it] ?: 0) + 1 }
                        v.assisterId?.let { aAssists[it] = (aAssists[it] ?: 0) + 1 }
                    }
                    events.add(0, MatchEvent(eid, v.minute, MatchEventType.GOAL, v.isHome, "جوووووول مؤكد بعد VAR! ${v.playerName} ($clubName) — $hGoals-$aGoals"))
                    banner = "VAR: هدف صحيح ✓ ${v.playerName}"
                    replayText = "إعادة الهدف المؤكد: ${v.playerName} ($clubName)"
                }
            }
            VarIncidentKind.PENALTY_BOX -> {
                if (v.awardsPenalty) {
                    val scored = Random.nextFloat() < 0.78f
                    if (scored) {
                        if (v.isHome) {
                            hGoals++; hOnTarget++
                            v.shooterId?.let { hScorers[it] = (hScorers[it] ?: 0) + 1 }
                        } else {
                            aGoals++; aOnTarget++
                            v.shooterId?.let { aScorers[it] = (aScorers[it] ?: 0) + 1 }
                        }
                        events.add(0, MatchEvent(eid, v.minute, MatchEventType.PENALTY, v.isHome, "ركلة جزاء بعد VAR! ${v.playerName} يسجل بنجاح لـ $clubName — $hGoals-$aGoals!"))
                        banner = "ركلة جزاء وهدف! ${v.playerName}"
                        replayText = "إعادة ركلة الجزاء: تسديدة ناجحة في الزاوية!"
                    } else {
                        events.add(0, MatchEvent(eid, v.minute, MatchEventType.SHOT_SAVED, v.isHome, "ركلة جزاء بعد VAR لكن الحارس يتصدى لتسديدة ${v.playerName}!"))
                        banner = "VAR: ركلة جزاء ضائعة!"
                    }
                } else {
                    events.add(0, MatchEvent(eid, v.minute, MatchEventType.VAR_CHECK, v.isHome, v.decisionTextAr))
                }
            }
        }

        return state.copy(
            homeGoals = hGoals,
            awayGoals = aGoals,
            homeOnTarget = hOnTarget,
            awayOnTarget = aOnTarget,
            homeScorers = hScorers,
            awayScorers = aScorers,
            homeAssists = hAssists,
            awayAssists = aAssists,
            activeVar = null,
            goalBanner = banner,
            goalBannerIsHome = bHome,
            goalReplayText = replayText,
            events = events.take(40)
        )
    }

    fun skipToFullTime(state: LiveMatchState, home: Club, away: Club, userClubId: String): LiveMatchState {
        var cur = state.copy(halfTimeDone = true, isHalfTime = false, isPaused = false)
        if (cur.activeVar != null) cur = resolveVarIncident(cur, home, away)
        while (!cur.isFinished && cur.minute < 90) {
            cur = stepMinute(cur, home, away, userClubId)
            if (cur.activeVar != null) cur = resolveVarIncident(cur, home, away)
        }
        return cur
    }

    private fun pickShooter(lineup: List<Player>): Player {
        val weighted = lineup.flatMap { p ->
            when (p.position.group) {
                PositionGroup.ATTACKER -> List(5) { p }
                PositionGroup.MIDFIELDER -> List(3) { p }
                PositionGroup.DEFENDER -> List(1) { p }
                PositionGroup.GOALKEEPER -> emptyList()
            }
        }
        return weighted.randomOrNull() ?: lineup.last()
    }

    fun quickSimulateFixture(fixture: Fixture, home: Club, away: Club): QuickSimResult {
        val homeRate = (home.attackRating * 0.55f + home.midfieldRating * 0.45f) * home.tactics.mentality.attackMod + 3f
        val awayRate = (away.attackRating * 0.55f + away.midfieldRating * 0.45f) * away.tactics.mentality.attackMod
        val homeDef = home.defenseRating * home.tactics.mentality.defenseMod
        val awayDef = away.defenseRating * away.tactics.mentality.defenseMod

        val homeExp = ((homeRate / awayDef) * 1.48f).coerceIn(0.45f, 3.3f)
        val awayExp = ((awayRate / homeDef) * 1.24f).coerceIn(0.35f, 2.8f)

        val hGoals = samplePoisson(homeExp).coerceIn(0, 6)
        val aGoals = samplePoisson(awayExp).coerceIn(0, 6)

        val hLineup = home.starters.ifEmpty { home.squad.take(11) }
        val aLineup = away.starters.ifEmpty { away.squad.take(11) }
        if (hLineup.isEmpty() || aLineup.isEmpty()) {
            return QuickSimResult(fixture.copy(played = true, homeGoals = hGoals, awayGoals = aGoals), emptyList(), emptyList(), emptyList(), emptyList())
        }
        val hScorers = List(hGoals) { pickShooter(hLineup).id }
        val hAssists = hScorers.mapNotNull { sid ->
            hLineup.filter { it.id != sid && it.position.group != PositionGroup.GOALKEEPER }.randomOrNull()?.id
                ?.takeIf { Random.nextFloat() < 0.72f }
        }
        val aScorers = List(aGoals) { pickShooter(aLineup).id }
        val aAssists = aScorers.mapNotNull { sid ->
            aLineup.filter { it.id != sid && it.position.group != PositionGroup.GOALKEEPER }.randomOrNull()?.id
                ?.takeIf { Random.nextFloat() < 0.72f }
        }
        return QuickSimResult(
            fixture = fixture.copy(played = true, homeGoals = hGoals, awayGoals = aGoals),
            homeScorerIds = hScorers,
            homeAssistIds = hAssists,
            awayScorerIds = aScorers,
            awayAssistIds = aAssists
        )
    }

    private fun samplePoisson(lambda: Float): Int {
        val l = kotlin.math.exp(-lambda.toDouble())
        var k = 0
        var p = 1.0
        do {
            k++
            p *= Random.nextDouble()
        } while (p > l && k < 10)
        return (k - 1).coerceAtLeast(0)
    }
}
