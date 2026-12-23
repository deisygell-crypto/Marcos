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

        return state.copy(
            clubs = mutableClubs,
            boardConfidence = nextConfidence,
            isSacked = isSackedNow || state.isSacked,
            incomingOffers = offers.take(8),
            jobOffers = jobs.take(6),
            newsFeed = news.take(30)
        )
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
