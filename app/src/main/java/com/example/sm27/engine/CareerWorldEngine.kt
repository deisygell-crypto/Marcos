package com.example.sm27.engine

import com.example.sm27.model.CareerState
import com.example.sm27.model.Club
import com.example.sm27.model.CoachCatalog
import com.example.sm27.model.IncomingOffer
import com.example.sm27.model.JobOffer
import com.example.sm27.model.NewsCategory
import com.example.sm27.model.NewsItem
import com.example.sm27.model.OfferType
import com.example.sm27.model.Player
import com.example.sm27.model.PresidencyCatalog
import com.example.sm27.model.PresidentPersonality
import com.example.sm27.model.SquadUnionState
import com.example.sm27.model.UnionDemand
import com.example.sm27.model.UnionDemandCategory
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Simulates the living 2027 football ecosystem after every matchday:
 * manager sackings & replacements, job offers, incoming bids, release clause triggers,
 * loan proposals, and rival tap-ups for players entering their final contract year.
 */
object CareerWorldEngine {

    fun processMatchdayEcosystem(
        state: CareerState,
        updatedClubs: List<Club>,
        userGoalsFor: Int,
        userGoalsAgainst: Int
    ): CareerState {
        val nextMatchday = state.currentMatchday + 1
        val nextDay = state.dayNumber + 3
        val news = state.newsFeed.toMutableList()
        var mutableClubs = updatedClubs.toMutableList()
        val offers = state.incomingOffers.filter { it.expiresMatchday >= nextMatchday }.toMutableList()
        val jobs = state.jobOffers.toMutableList()

        // 1. Update board confidence based on latest result & league standing
        val resultDelta = when {
            userGoalsFor > userGoalsAgainst -> 5 + if (userGoalsFor - userGoalsAgainst >= 2) 3 else 0
            userGoalsFor == userGoalsAgainst -> -1
            else -> -8 - if (userGoalsAgainst - userGoalsFor >= 2) 4 else 0
        }
        val nextConfidence = (state.boardConfidence + resultDelta).coerceIn(5, 100)
        val userClub = mutableClubs.firstOrNull { it.id == state.userClubId } ?: mutableClubs.first()

        // 2. AI Manager Sackings & Appointments across leagues
        if (nextMatchday >= 2 && Random.nextFloat() < 0.72f) {
            val aiCandidates = mutableClubs.filter { it.id != state.userClubId }
            val sackedClub = aiCandidates.shuffled().firstOrNull()
            if (sackedClub != null) {
                val oldCoach = sackedClub.managerNameAr.ifBlank { CoachCatalog.initialCoachFor(sackedClub.id) }
                val newCoach = CoachCatalog.replacementCoach(oldCoach)
                mutableClubs = mutableClubs.map { c ->
                    if (c.id == sackedClub.id) c.copy(managerNameAr = newCoach) else c
                }.toMutableList()
                news.add(
                    0,
                    NewsItem(
                        id = "sack_${nextMatchday}_${sackedClub.id}_${Random.nextInt(999)}",
                        dayNumber = nextDay,
                        matchday = nextMatchday,
                        category = NewsCategory.MANAGER,
                        headlineAr = "إقالة رسمية: ${sackedClub.nameAr} يقيل المدرب $oldCoach",
                        bodyAr = "بسبب تراجع النتائج في ${sackedClub.leagueName}، تعاقد النادي مع $newCoach خلفاً له."
                    )
                )
            }
        }

        // 3. Incoming Transfer / Release Clause / Loan / Tap-Up Bids on User Players
        if (offers.size < 5 && Random.nextFloat() < 0.68f) {
            val target = userClub.squad.filter { !it.isOnLoan }.shuffled().firstOrNull()
            val buyer = mutableClubs.filter { it.id != userClub.id && it.budgetM >= 5f }.shuffled().firstOrNull()
            if (target != null && buyer != null) {
                val roll = Random.nextFloat()
                val offerType = when {
                    target.contractYears <= 1 && roll < 0.36f -> OfferType.TAP_UP_WARNING
                    roll < 0.56f && state.transferWindow.isOpen -> OfferType.TRANSFER_BID
                    roll < 0.78f && state.transferWindow.isOpen && buyer.budgetM >= target.effectiveReleaseClauseM * 0.6f -> OfferType.RELEASE_CLAUSE
                    else -> OfferType.LOAN_BID
                }
                val feeM = when (offerType) {
                    OfferType.RELEASE_CLAUSE -> target.effectiveReleaseClauseM
                    OfferType.LOAN_BID -> ((target.valueM * 0.16f) * 10f).roundToInt() / 10f
                    OfferType.TAP_UP_WARNING -> 0f
                    OfferType.TRANSFER_BID -> ((target.valueM * (0.95f + Random.nextFloat() * 0.3f)) * 10f).roundToInt() / 10f
                }.coerceAtLeast(if (offerType == OfferType.TAP_UP_WARNING) 0f else 0.8f)

                offers.add(
                    0,
                    IncomingOffer(
                        id = "off_${nextMatchday}_${target.id}_${Random.nextInt(999)}",
                        playerId = target.id,
                        playerName = target.name,
                        fromClubId = buyer.id,
                        fromClubName = buyer.nameAr,
                        type = offerType,
                        feeM = feeM,
                        wageOfferK = (target.wageK * 1.25f).roundToInt(),
                        expiresMatchday = nextMatchday + 2
                    )
                )

                val headline = when (offerType) {
                    OfferType.TAP_UP_WARNING -> "تحذير! ${buyer.nameAr} يتفاوض سرياً مع ${target.name}"
                    OfferType.RELEASE_CLAUSE -> "عاجل: ${buyer.nameAr} يستعد لكسر الشرط الجزائي لـ ${target.name}"
                    OfferType.LOAN_BID -> "طلب إعارة: ${buyer.nameAr} يطلب استعارة ${target.name}"
                    OfferType.TRANSFER_BID -> "عرض رسمي: ${buyer.nameAr} يعرض €${feeM}M لضم ${target.name}"
                }
                news.add(
                    0,
                    NewsItem(
                        id = "news_off_${Random.nextInt(99999)}",
                        dayNumber = nextDay,
                        matchday = nextMatchday,
                        category = NewsCategory.TRANSFER,
                        headlineAr = headline,
                        bodyAr = "افتح قسم العروض في السوق للرد على العرض أو تجديد عقد اللاعب."
                    )
                )
            }
        }

        // 4. User Sacking Check or Prestigious Job Offers!
        val isSackedNow = nextConfidence <= 22 && nextMatchday >= 3
        if (isSackedNow || (jobs.size < 4 && (nextMatchday % 2 == 0 || state.managerStats.wins >= 2))) {
            val wantedCount = if (isSackedNow) 3 else 1
            val candidates = mutableClubs.filter { c ->
                c.id != userClub.id && jobs.none { it.clubId == c.id }
            }.sortedByDescending {
                if (isSackedNow) -kotlin.math.abs(it.reputation - (userClub.reputation - 6))
                else it.reputation - Random.nextInt(0, 18)
            }.take(wantedCount)

            candidates.forEach { c ->
                val salary = (65 + c.reputation * 2).coerceIn(70, 320)
                val obj = when {
                    c.reputation >= 88 -> "تحقيق لقب الدوري ودوري الأبطال"
                    c.reputation >= 80 -> "التأهل الأوروبي والمنافسة على الكأس"
                    else -> "تثبيت الفريق في منتصف الجدول وبناء جيل شاب"
                }
                jobs.add(
                    0,
                    JobOffer(
                        id = "job_${nextMatchday}_${c.id}_${Random.nextInt(999)}",
                        clubId = c.id,
                        clubNameAr = c.nameAr,
                        leagueNameAr = c.leagueName,
                        reputation = c.reputation,
                        budgetM = c.budgetM,
                        salaryK = salary,
                        contractYears = Random.nextInt(2, 5),
                        objectiveAr = obj,
                        primaryColorHex = c.primaryColorHex,
                        secondaryColorHex = c.secondaryColorHex
                    )
                )
                news.add(
                    0,
                    NewsItem(
                        id = "news_job_${Random.nextInt(99999)}",
                        dayNumber = nextDay,
                        matchday = nextMatchday,
                        category = NewsCategory.JOB_OFFER,
                        headlineAr = "عرض توظيف! ${c.nameAr} يطلب التعاقد معك",
                        bodyAr = "راتب €${salary}K أسبوعياً وميزانية انتقالات €${c.budgetM}M • الهدف: $obj"
                    )
                )
            }
        }

        if (isSackedNow && !state.isSacked) {
            news.add(
                0,
                NewsItem(
                    id = "user_sacked_${nextMatchday}",
                    dayNumber = nextDay,
                    matchday = nextMatchday,
                    category = NewsCategory.BOARD,
                    headlineAr = "قرار إقالة: إدارة ${userClub.nameAr} تنهي تعاقدك!",
                    bodyAr = "تراجعت ثقة الإدارة إلى $nextConfidence%. يمكنك قبول أحد عروض الأندية الجديدة لإكمال مسيرتك!"
                )
            )
        }

        // 5. Evolve Club President (simulated presidency pressure)
        val curPres = state.clubPresident ?: PresidencyCatalog.buildForClub(userClub)
        val patienceShift = when {
            userGoalsFor > userGoalsAgainst -> 3
            userGoalsFor == userGoalsAgainst -> -2
            curPres.personality == PresidentPersonality.IMPATIENT -> -10
            else -> -5
        }
        val nextPatience = (curPres.patiencePct + patienceShift).coerceIn(10, 100)
        val nextPresDirective = when {
            nextConfidence <= 35 -> "تحذير رسمي من الرئيس ${curPres.nameAr}: لا بد من الفوز في الجولة القادمة وإلا ستتم إقالتك!"
            userGoalsFor > userGoalsAgainst && userGoalsFor - userGoalsAgainst >= 2 ->
                "الرئيس ${curPres.nameAr} يشيد بالأداء الهجومي ويدعم خططك في السوق."
            curPres.personality == PresidentPersonality.YOUTH_FIRST ->
                "الرئاسة تذكّرك بضرورة ترقية ومشاركة مواهب الأكاديمية هذا الموسم."
            curPres.personality == PresidentPersonality.ECONOMY ->
                "احذر من تجاوز الميزانية — الإدارة تراقب قيمة كل صفقة بدقة."
            else -> curPres.directiveAr
        }
        val updatedPresident = curPres.copy(
            patiencePct = nextPatience,
            approvalPct = nextConfidence,
            directiveAr = nextPresDirective,
            pressureLevelAr = when {
                nextPatience <= 35 -> "خطير جداً"
                nextPatience <= 60 -> "مرتفع"
                else -> "متوسط"
            }
        )

        // 6. Evolve Strong Players' Union / Dressing Room Power
        val curUnion = state.squadUnion ?: PresidencyCatalog.buildInitialUnion(userClub)
        val avgStam = if (userClub.squad.isEmpty()) 85 else userClub.squad.map { it.stamina }.average().roundToInt()
        val avgMorale = userClub.avgMorale
        val unionSatDelta = when {
            userGoalsFor > userGoalsAgainst -> 4
            userGoalsFor == userGoalsAgainst -> -1
            else -> -6
        } + (if (avgStam < 70) -6 else 1)
        val nextUnionSat = (curUnion.satisfactionPct + unionSatDelta).coerceIn(15, 100)
        val nextStrikeRisk = (100 - nextUnionSat + (if (avgStam < 68) 16 else 0) + (if (userGoalsFor < userGoalsAgainst) 8 else 0)).coerceIn(4, 95)

        var activeDemand = curUnion.activeDemand
        if (activeDemand == null && nextMatchday >= 2 && (avgStam < 74 || avgMorale < 75 || Random.nextFloat() < 0.45f)) {
            val captainName = curUnion.captainName.ifBlank { userClub.starters.firstOrNull()?.name ?: "القائد" }
            val benchStar = userClub.bench.maxByOrNull { it.overall }
            val roll = Random.nextFloat()
            activeDemand = when {
                avgStam < 74 -> UnionDemand(
                    id = "union_rest_${nextMatchday}",
                    titleAr = "مطالبة النقابة بيوم راحة فوري",
                    bodyAr = "بقيادة $captainName، تعترض نقابة اللاعبين على ضغط التدريبات (متوسط اللياقة $avgStam%) وتطالب بيوم راحة واستشفاء قبل المباراة القادمة!",
                    category = UnionDemandCategory.REST,
                    affectedPlayerName = captainName,
                    acceptLabelAr = "منح راحة واستشفاء (+لياقة +رضا)",
                    rejectLabelAr = "رفض الطلب وفرض التدريب",
                    costM = 0f,
                    createdDay = nextDay
                )
                roll < 0.34f && benchStar != null -> UnionDemand(
                    id = "union_play_${nextMatchday}_${benchStar.id}",
                    titleAr = "ضغط غرفة الملابس لإشراك ${benchStar.name}",
                    bodyAr = "النقابة تتدخل لدعم ${benchStar.name} (${benchStar.overall} OVR) وتطالب بفرصة أساسية أو تعويض نفسي للحفاظ على وحدة التشكيلة.",
                    category = UnionDemandCategory.PLAYTIME,
                    affectedPlayerName = benchStar.name,
                    acceptLabelAr = "التفاهم ووعد بفرصة (+وحدة)",
                    rejectLabelAr = "تأكيد صلاحيات المدرب",
                    costM = 0f,
                    createdDay = nextDay
                )
                roll < 0.68f -> {
                    val bonusCost = (userClub.budgetM * 0.06f).coerceIn(0.6f, 6.0f).let { (it * 10f).roundToInt() / 10f }
                    UnionDemand(
                        id = "union_wage_${nextMatchday}",
                        titleAr = "مطلب مكافأة مالية من النقابة",
                        bodyAr = "أعضاء النقابة بقيادة $captainName يطالبون بمكافأة تحفيزية (€${bonusCost}M) مقابل الحفاظ على الروح العالية والقتال في الملعب.",
                        category = UnionDemandCategory.WAGES,
                        affectedPlayerName = captainName,
                        acceptLabelAr = "صرف المكافأة (-€${bonusCost}M)",
                        rejectLabelAr = "رفض الصرف (يزيد التوتر)",
                        costM = bonusCost,
                        createdDay = nextDay
                    )
                }
                else -> UnionDemand(
                    id = "union_tactics_${nextMatchday}",
                    titleAr = "اجتماع طارئ حول التكتيك",
                    bodyAr = "نجوم الفريق يطلبون مرونة تكتيكية أكبر وحرية في التحرك داخل الملعب قبل المواجهة القادمة.",
                    category = UnionDemandCategory.TACTICS,
                    affectedPlayerName = captainName,
                    acceptLabelAr = "الاستماع لأفكار اللاعبين (+معنويات)",
                    rejectLabelAr = "التمسك بخطة المدرب",
                    costM = 0f,
                    createdDay = nextDay
                )
            }
            news.add(
                0,
                NewsItem(
                    id = "news_union_${nextMatchday}_${Random.nextInt(999)}",
                    dayNumber = nextDay,
                    matchday = nextMatchday,
                    category = NewsCategory.BOARD,
                    headlineAr = "تحرك من نقابة اللاعبين: ${activeDemand.titleAr}",
                    bodyAr = activeDemand.bodyAr
                )
            )
        }

        val updatedUnion = curUnion.copy(
            powerPct = (52 + (userClub.reputation - 55) / 2 + userClub.squad.count { it.overall >= 82 } * 2).coerceIn(45, 95),
            unityPct = ((userClub.chemistry * 0.55f) + (nextUnionSat * 0.45f)).roundToInt().coerceIn(25, 98),
            satisfactionPct = nextUnionSat,
            strikeRiskPct = nextStrikeRisk,
            activeDemand = activeDemand
        )

        return state.copy(
            clubs = mutableClubs,
            boardConfidence = nextConfidence,
            isSacked = isSackedNow || state.isSacked,
            incomingOffers = offers.take(8),
            jobOffers = jobs.take(6),
            newsFeed = news.take(30),
            clubPresident = updatedPresident,
            squadUnion = updatedUnion,
            daysUntilNextMatch = 3
        )
    }

    /**
     * Resolves an active Players' Union demand with real squad, budget, and board presidency consequences.
     */
    fun applyUnionResponse(state: CareerState, accept: Boolean): Pair<CareerState, String> {
        val union = state.effectiveUnion
        val demand = union.activeDemand ?: return state to "لا يوجد مطلب نشط من النقابة حالياً."
        val club = state.userClub
        val pres = state.effectivePresident

        if (accept && demand.costM > 0f && club.budgetM < demand.costM) {
            return state to "الميزانية غير كافية لصرف مكافأة النقابة (€${demand.costM}M)!"
        }

        val updatedClub = club.copy(
            budgetM = if (accept && demand.costM > 0f) ((club.budgetM - demand.costM) * 10f).roundToInt() / 10f else club.budgetM,
            squad = club.squad.map { p ->
                when {
                    accept && demand.category == UnionDemandCategory.REST -> p.copy(
                        stamina = (p.stamina + 14).coerceAtMost(100),
                        morale = (p.morale + 7).coerceAtMost(100)
                    )
                    accept -> p.copy(morale = (p.morale + 8).coerceAtMost(100))
                    else -> p.copy(morale = (p.morale - 7).coerceAtLeast(35))
                }
            }
        )

        val outcomeMsg = if (accept) {
            "وافقت على «${demand.titleAr}»: ارتفعت معنويات غرفة الملابس وتماسكت النقابة."
        } else {
            "رفضت «${demand.titleAr}»: فرضت سلطتك لكن توتر النقابة ارتفع!"
        }
        val nextSat = if (accept) (union.satisfactionPct + 14).coerceAtMost(100) else (union.satisfactionPct - 13).coerceAtLeast(15)
        val nextBoard = if (accept) (state.boardConfidence + if (demand.costM > 0f) -2 else 2) else (state.boardConfidence + 1)
        val nextUnion = union.copy(
            satisfactionPct = nextSat,
            unityPct = if (accept) (union.unityPct + 8).coerceAtMost(99) else (union.unityPct - 9).coerceAtLeast(25),
            strikeRiskPct = if (accept) (union.strikeRiskPct - 18).coerceAtLeast(4) else (union.strikeRiskPct + 18).coerceAtMost(95),
            activeDemand = null,
            resolvedCount = union.resolvedCount + 1,
            lastOutcomeAr = outcomeMsg
        )
        val nextPres = pres.copy(
            approvalPct = nextBoard.coerceIn(5, 100),
            directiveAr = if (!accept && nextSat < 45) "الرئاسة قلقة من تصاعد غضب نقابة اللاعبين داخل غرفة الملابس!" else pres.directiveAr
        )
        val nextClubs = state.clubs.map { if (it.id == club.id) updatedClub else it }
        return state.copy(
            clubs = nextClubs,
            boardConfidence = nextBoard.coerceIn(5, 100),
            squadUnion = nextUnion,
            clubPresident = nextPres,
            newsFeed = (listOf(
                NewsItem(
                    id = "union_res_${System.nanoTime()}",
                    dayNumber = state.dayNumber,
                    matchday = state.currentMatchday,
                    category = NewsCategory.BOARD,
                    headlineAr = if (accept) "اتفاق مع نقابة اللاعبين" else "صدام داخل غرفة الملابس!",
                    bodyAr = outcomeMsg
                )
            ) + state.newsFeed).take(30)
        ) to outcomeMsg
    }

    /**
     * Generates a fresh job offer manually (e.g. if user wants to explore the coaching market anytime).
     */
    fun generateScoutedJobOffer(state: CareerState): JobOffer? {
        val existingIds = state.jobOffers.map { it.clubId }.toSet() + state.userClubId
        val target = state.clubs.filter { it.id !in existingIds }.shuffled().firstOrNull() ?: return null
        val salary = (65 + target.reputation * 2).coerceIn(70, 320)
        return JobOffer(
            id = "job_req_${target.id}_${System.nanoTime()}",
            clubId = target.id,
            clubNameAr = target.nameAr,
            leagueNameAr = target.leagueName,
            reputation = target.reputation,
            budgetM = target.budgetM,
            salaryK = salary,
            contractYears = Random.nextInt(2, 5),
            objectiveAr = if (target.reputation >= 85) "حصد البطولات والمنافسة القارية" else "تطوير الفريق والمنافسة على المراكز المتقدمة",
            primaryColorHex = target.primaryColorHex,
            secondaryColorHex = target.secondaryColorHex
        )
    }

    fun evaluateRenewal(
        player: Player,
        offeredWageK: Int,
        offeredYears: Int,
        offeredClauseM: Float,
        signOnBonusM: Float
    ): RenewalOutcome {
        val expectedWage = (player.wageK * (if (player.overall >= 85) 1.28f else 1.15f) + if (player.contractMood < 0) 15 else 0).roundToInt()
        val stallChance = when {
            player.contractYears <= 1 && player.overall >= 82 -> 0.45f
            player.contractMood < 0 -> 0.35f
            else -> 0.16f
        }
        val minClause = (player.valueM * 1.45f).coerceAtLeast(2f)
        val clauseTooHigh = offeredClauseM > player.valueM * 3.8f

        return when {
            offeredWageK < (expectedWage * 0.88f).roundToInt() && signOnBonusM < 1.5f -> {
                val counterWage = (expectedWage * 1.1f).roundToInt()
                RenewalOutcome.Stalled(
                    demandWageK = counterWage,
                    reasonAr = "${player.name} يماطل في التجديد ويطالب براتب لا يقل عن €${counterWage}K أسبوعياً!"
                )
            }
            clauseTooHigh -> {
                RenewalOutcome.Stalled(
                    demandWageK = expectedWage,
                    reasonAr = "${player.name} يرفض الشرط الجزائي المرتفع (€${offeredClauseM}M) ويطلب تخفيضه!"
                )
            }
            Random.nextFloat() < stallChance && offeredWageK < (expectedWage * 1.18f).roundToInt() -> {
                val demand = (expectedWage * 1.22f).roundToInt()
                RenewalOutcome.Stalled(
                    demandWageK = demand,
                    reasonAr = "وكيل ${player.name} يماطل وينتظر عروضاً خارجية! ارفع العرض إلى €${demand}K للحسم الفوري."
                )
            }
            else -> RenewalOutcome.Accepted(
                messageAr = "تم تمديد عقد ${player.name} لـ $offeredYears سنوات براتب €${offeredWageK}K وشرط جزائي €${offeredClauseM}M!"
            )
        }
    }
}

sealed class RenewalOutcome {
    data class Accepted(val messageAr: String) : RenewalOutcome()
    data class Stalled(val demandWageK: Int, val reasonAr: String) : RenewalOutcome()
}
