package com.example.sm27.data

import com.example.sm27.model.CareerState
import com.example.sm27.model.Club
import com.example.sm27.model.CompetitionType
import com.example.sm27.model.CupFixture
import com.example.sm27.model.Fixture
import com.example.sm27.model.FormationType
import com.example.sm27.model.LeagueEntry
import com.example.sm27.model.Mentality
import com.example.sm27.model.NationalTeam
import com.example.sm27.model.Player
import com.example.sm27.model.PlayerPosition
import com.example.sm27.model.PlayerPosition.AM
import com.example.sm27.model.PlayerPosition.CB
import com.example.sm27.model.PlayerPosition.CM
import com.example.sm27.model.PlayerPosition.DM
import com.example.sm27.model.PlayerPosition.GK
import com.example.sm27.model.PlayerPosition.LB
import com.example.sm27.model.PlayerPosition.LW
import com.example.sm27.model.PlayerPosition.RB
import com.example.sm27.model.PlayerPosition.RW
import com.example.sm27.model.PlayerPosition.ST
import com.example.sm27.model.PressingStyle
import com.example.sm27.model.SquadTier
import com.example.sm27.model.TacticsConfig
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

object SeedData {

    private val defaultSquadSlots = listOf(
        GK, LB, CB, CB, RB, DM, CM, AM, LW, ST, RW,
        GK, CB, CM, ST, LW
    )

    private val youthPositions = listOf(GK, CB, LB, CM, AM, ST)

    private fun makePlayer(
        clubId: String,
        idx: Int,
        name: String,
        num: Int,
        pos: PlayerPosition,
        age: Int,
        ovr: Int,
        countryCode: String,
        tier: SquadTier = SquadTier.FIRST_TEAM
    ): Player {
        val seed = abs((clubId + idx + name + tier.name).hashCode())
        val rng = Random(seed)
        fun stat(base: Int) = (base + rng.nextInt(-4, 5)).coerceIn(36, 99)

        val stats = when (pos) {
            GK -> listOf(stat(50), stat(32), stat(66), stat(54), stat(ovr), stat(ovr - 2))
            CB -> listOf(stat(ovr - 9), stat(48), stat(ovr - 11), stat(ovr - 14), stat(ovr + 2), stat(ovr + 1))
            LB, RB -> listOf(stat(ovr + 3), stat(60), stat(ovr - 6), stat(ovr - 4), stat(ovr - 2), stat(ovr - 4))
            DM -> listOf(stat(ovr - 6), stat(66), stat(ovr - 1), stat(ovr - 5), stat(ovr + 1), stat(ovr))
            CM -> listOf(stat(ovr - 4), stat(ovr - 7), stat(ovr + 2), stat(ovr - 1), stat(ovr - 8), stat(ovr - 5))
            AM -> listOf(stat(ovr - 1), stat(ovr - 2), stat(ovr + 2), stat(ovr + 3), stat(52), stat(ovr - 11))
            LW, RW -> listOf(stat(ovr + 5), stat(ovr - 2), stat(ovr - 5), stat(ovr + 3), stat(46), stat(ovr - 9))
            ST -> listOf(stat(ovr), stat(ovr + 3), stat(ovr - 9), stat(ovr - 2), stat(42), stat(ovr - 2))
        }
        val pot = when (tier) {
            SquadTier.U19 -> (ovr + rng.nextInt(14, 24)).coerceIn(72, 94)
            SquadTier.U21 -> (ovr + rng.nextInt(9, 17)).coerceIn(74, 93)
            SquadTier.FIRST_TEAM -> (ovr + (if (age <= 21) rng.nextInt(5, 10) else if (age <= 25) rng.nextInt(1, 5) else 0)).coerceAtMost(96)
        }
        val rawValue = when {
            ovr >= 90 -> 115f + rng.nextInt(0, 40)
            ovr >= 86 -> 65f + rng.nextInt(0, 32)
            ovr >= 82 -> 32f + rng.nextInt(0, 22)
            ovr >= 78 -> 14f + rng.nextInt(0, 14)
            ovr >= 72 -> 5f + rng.nextInt(0, 7)
            else -> 0.8f + rng.nextFloat() * 2.5f
        } * (if (age <= 22) 1.2f else if (age >= 31) 0.65f else 1f)
        val valueM = ((rawValue * 10f).roundToInt() / 10f).coerceAtLeast(0.5f)
        val wageK = (valueM * 2.0f).roundToInt().coerceIn(8, 360)
        val natAr = WorldCatalog.countryNameAr[countryCode] ?: "دولي"

        return Player(
            id = "${clubId}_${tier.name.lowercase()}_p$idx",
            name = name,
            shirtNumber = num,
            position = pos,
            age = age,
            overall = ovr.coerceIn(50, 96),
            potential = pot,
            pace = stats[0],
            shooting = stats[1],
            passing = stats[2],
            dribbling = stats[3],
            defending = stats[4],
            physical = stats[5],
            stamina = rng.nextInt(88, 100),
            morale = rng.nextInt(76, 92),
            valueM = valueM,
            wageK = wageK,
            clubId = clubId,
            nationality = natAr,
            countryCode = countryCode,
            faceSeed = seed,
            squadTier = tier,
            contractYears = if (tier != SquadTier.FIRST_TEAM) rng.nextInt(2, 5) else if (rng.nextFloat() < 0.24f) 1 else rng.nextInt(2, 5),
            releaseClauseM = ((valueM * (1.8f + rng.nextFloat() * 0.9f)) * 10f).roundToInt() / 10f
        )
    }

    private fun generateName(cc: String, seed: Int): String {
        val fPool = WorldCatalog.firstNamesByCode[cc] ?: WorldCatalog.firstNamesByCode["ENG"]!!
        val lPool = WorldCatalog.lastNamesByCode[cc] ?: WorldCatalog.lastNamesByCode["ENG"]!!
        val rng = Random(seed)
        return "${fPool[rng.nextInt(fPool.size)]} ${lPool[rng.nextInt(lPool.size)]}"
    }

    fun generateYouthProspect(club: Club, tier: SquadTier, seq: Int): Player {
        val pos = youthPositions[seq % youthPositions.size]
        val age = if (tier == SquadTier.U19) Random.nextInt(16, 19) else Random.nextInt(19, 22)
        val baseOvr = (club.averageOvr - (if (tier == SquadTier.U19) 18 else 12) + club.academyLevel * 2).coerceIn(54, 78)
        val seed = abs("${club.id}_${tier.name}_${seq}_${System.nanoTime()}".hashCode())
        val name = generateName(club.countryCode, seed)
        return makePlayer(
            clubId = club.id,
            idx = 100 + seq,
            name = name,
            num = 40 + (seq % 50),
            pos = pos,
            age = age,
            ovr = baseOvr + Random.nextInt(-2, 4),
            countryCode = club.countryCode,
            tier = tier
        )
    }

    private fun buildClub(seed: ClubSeed): Club {
        val rng = Random(abs(seed.id.hashCode()))
        val players = mutableListOf<Player>()
        val usedPositions = mutableListOf<PlayerPosition>()

        // Insert curated marquee stars first
        seed.stars.forEachIndexed { idx, star ->
            players.add(
                makePlayer(
                    clubId = seed.id,
                    idx = idx + 1,
                    name = star.name,
                    num = star.num,
                    pos = star.pos,
                    age = star.age,
                    ovr = star.ovr,
                    countryCode = star.countryCode ?: seed.countryCode
                )
            )
            usedPositions.add(star.pos)
        }

        // Fill remaining slots up to 16 first-team players
        var idx = players.size + 1
        var shirt = 2
        val neededSlots = defaultSquadSlots.toMutableList()
        usedPositions.forEach { pos -> neededSlots.remove(pos) }
        while (players.size < 16) {
            val pos = neededSlots.removeFirstOrNull() ?: defaultSquadSlots[players.size % defaultSquadSlots.size]
            val age = rng.nextInt(20, 32)
            val ovr = (seed.baseOvr + rng.nextInt(-4, 4)).coerceIn(64, 88)
            val nm = generateName(seed.countryCode, abs((seed.id + idx * 31).hashCode()))
            while (players.any { it.shirtNumber == shirt }) shirt++
            players.add(makePlayer(seed.id, idx++, nm, shirt++, pos, age, ovr, seed.countryCode))
        }

        // Youth Academy U21 (6 players)
        val u21 = (0 until 6).map { i ->
            val pos = youthPositions[i]
            val age = 19 + (i % 3)
            val ovr = (seed.baseOvr - 12 + rng.nextInt(-2, 4)).coerceIn(58, 76)
            val nm = generateName(seed.countryCode, abs((seed.id + "u21_$i").hashCode()))
            makePlayer(seed.id, i + 1, nm, 31 + i, pos, age, ovr, seed.countryCode, SquadTier.U21)
        }

        // Youth Academy U19 (6 players)
        val u19 = (0 until 6).map { i ->
            val pos = youthPositions[i]
            val age = 16 + (i % 3)
            val ovr = (seed.baseOvr - 18 + rng.nextInt(-2, 4)).coerceIn(54, 71)
            val nm = generateName(seed.countryCode, abs((seed.id + "u19_$i").hashCode()))
            makePlayer(seed.id, i + 1, nm, 60 + i, pos, age, ovr, seed.countryCode, SquadTier.U19)
        }

        // Build optimal starting XI matching 4-3-3
        val formation = FormationType.F433
        val available = players.toMutableList()
        val startIds = mutableListOf<String>()
        formation.slots.forEach { slot ->
            val pick = available
                .filter { it.position.group == slot.preferredGroup }
                .maxByOrNull { it.overall }
                ?: available.maxByOrNull { it.overall }
            if (pick != null) {
                startIds.add(pick.id)
                available.remove(pick)
            }
        }

        val league = WorldCatalog.leagueById(seed.leagueId)
        val baseFacility = when {
            seed.rep >= 90 -> 3
            seed.rep >= 80 -> 2
            else -> 1
        }
        return Club(
            id = seed.id,
            nameAr = seed.nameAr,
            shortCode = seed.shortCode,
            leagueName = league.nameAr,
            primaryColorHex = seed.primaryHex,
            secondaryColorHex = seed.secondaryHex,
            budgetM = seed.budgetM,
            reputation = seed.rep,
            stadiumName = seed.stadiumAr,
            stadiumLevel = baseFacility,
            trainingLevel = baseFacility,
            academyLevel = baseFacility,
            medicalLevel = baseFacility,
            scoutingLevel = baseFacility,
            sponsorLevel = baseFacility,
            leagueId = seed.leagueId,
            countryCode = seed.countryCode,
            managerNameAr = com.example.sm27.model.CoachCatalog.initialCoachFor(seed.id),
            honors = ClubHonorsCatalog.honorsFor(seed.id),
            tactics = TacticsConfig(
                formation = formation,
                mentality = if (seed.rep >= 86) Mentality.ATTACKING else Mentality.BALANCED,
                pressing = if (seed.rep >= 84) PressingStyle.HIGH else PressingStyle.NORMAL
            ),
            squad = players,
            academyU21 = u21,
            academyU19 = u19,
            startingIds = startIds
        )
    }

    private fun buildFreeAgents(): List<Player> {
        val seeds = listOf(
            Triple("سيرجيو راموس", CB, "ESP") to 79,
            Triple("بول بوغبا", CM, "FRA") to 81,
            Triple("كيلور نافاس", GK, "ESP") to 79,
            Triple("حكيم زياش", RW, "MAR") to 80,
            Triple("ديلي آلي", AM, "ENG") to 76,
            Triple("ماتس هوملز", CB, "GER") to 80,
            Triple("ميمفيس ديباي", ST, "NED") to 81,
            Triple("مصطفى محمد", ST, "EGY") to 78,
            Triple("زيدان إقبال", CM, "IRQ") to 79,
            Triple("فهد المولد", RW, "KSA") to 74,
            Triple("يوسف عطال", RB, "ALG") to 77,
            Triple("أنتوني مارسيال", ST, "FRA") to 77,
            Triple("رافائيل فاران", CB, "FRA") to 79,
            Triple("داني كارفاخال", RB, "ESP") to 82
        )
        return seeds.mapIndexed { idx, (info, ovr) ->
            val (name, pos, cc) = info
            makePlayer("free", idx + 1, name, 10 + idx, pos, 24 + (idx % 10), ovr, cc).copy(
                valueM = 0f,
                wageK = (25 + (ovr - 70) * 6).coerceAtLeast(20)
            )
        }
    }

    private fun buildNationalTeams(): List<NationalTeam> {
        return WorldCatalog.nationalSeeds.map { seed ->
            val squad = mutableListOf<Player>()
            seed.stars.forEachIndexed { i, star ->
                squad.add(
                    makePlayer(
                        clubId = seed.id,
                        idx = i + 1,
                        name = star.name,
                        num = star.num,
                        pos = star.pos,
                        age = star.age,
                        ovr = star.ovr,
                        countryCode = star.countryCode ?: seed.countryCode
                    )
                )
            }
            var idx = squad.size + 1
            while (squad.size < 16) {
                val pos = defaultSquadSlots[squad.size % defaultSquadSlots.size]
                val nm = generateName(seed.countryCode, abs((seed.id + idx * 17).hashCode()))
                squad.add(
                    makePlayer(seed.id, idx++, nm, idx + 1, pos, 23 + (idx % 7), (seed.rating - 4 + (idx % 6)).coerceIn(70, 88), seed.countryCode)
                )
            }
            NationalTeam(
                id = seed.id,
                nameAr = seed.nameAr,
                shortCode = seed.shortCode,
                countryCode = seed.countryCode,
                regionLabelAr = seed.regionLabelAr,
                primaryColorHex = seed.primaryHex,
                secondaryColorHex = seed.secondaryHex,
                rating = seed.rating,
                squad = squad
            )
        }
    }

    fun initialClubs(): List<Club> = WorldCatalog.clubs.map { buildClub(it) }

    fun generateDoubleRoundRobinFixtures(clubIds: List<String>, leagueId: String): List<Fixture> {
        val teams = clubIds.toMutableList()
        if (teams.size % 2 != 0) teams.add("BYE")
        val n = teams.size
        val halfRounds = n - 1
        val matchesPerRound = n / 2
        val result = mutableListOf<Fixture>()
        var fixtureIdx = 1

        val rotating = teams.toMutableList()
        for (round in 0 until halfRounds) {
            for (m in 0 until matchesPerRound) {
                val home = rotating[m]
                val away = rotating[n - 1 - m]
                if (home != "BYE" && away != "BYE") {
                    val h = if (round % 2 == 0) home else away
                    val a = if (round % 2 == 0) away else home
                    result.add(Fixture("fx_${leagueId}_${fixtureIdx++}", round + 1, h, a, leagueId = leagueId))
                    result.add(Fixture("fx_${leagueId}_${fixtureIdx++}", round + 1 + halfRounds, a, h, leagueId = leagueId))
                }
            }
            val fixed = rotating[0]
            val rest = rotating.drop(1)
            rotating.clear()
            rotating.add(fixed)
            rotating.add(rest.last())
            rotating.addAll(rest.dropLast(1))
        }
        return result.sortedBy { it.matchday }
    }

    fun generateCupBracket(competition: CompetitionType, teamIds: List<String>): List<CupFixture> {
        val unique = teamIds.distinct().take(8).toMutableList()
        if (unique.size < 8) return emptyList()
        return listOf(
            CupFixture("${competition.name.lowercase()}_qf_1", competition, "ربع النهائي", 0, unique[0], unique[7]),
            CupFixture("${competition.name.lowercase()}_qf_2", competition, "ربع النهائي", 0, unique[3], unique[4]),
            CupFixture("${competition.name.lowercase()}_qf_3", competition, "ربع النهائي", 0, unique[1], unique[6]),
            CupFixture("${competition.name.lowercase()}_qf_4", competition, "ربع النهائي", 0, unique[2], unique[5])
        )
    }

    fun createAllCompetitions(clubs: List<Club>, userClubId: String): List<CupFixture> {
        val userClub = clubs.firstOrNull { it.id == userClubId } ?: clubs.first()
        val cups = mutableListOf<CupFixture>()

        // Domestic Cup (user league clubs + top 2 rivals from nearby tier/region)
        val sameLeague = clubs.filter { it.leagueId == userClub.leagueId }.map { it.id }
        val sameCountry = clubs.filter { it.countryCode == userClub.countryCode && it.id !in sameLeague }.map { it.id }
        val extra = clubs.filter { it.id !in sameLeague && it.id !in sameCountry }.sortedByDescending { it.reputation }.map { it.id }
        val domPool = (sameLeague + sameCountry + extra).take(8)
        cups.addAll(generateCupBracket(CompetitionType.DOMESTIC_CUP, domPool))

        // UCL (top 8 European clubs including user if European or strong club)
        val euroTop = clubs.filter { it.leagueId in setOf("epl", "laliga", "seriea", "bundesliga", "ligue1", "pt", "nl") }
            .sortedByDescending { it.reputation }
            .map { it.id }
        val uclPool = (listOf(userClub.id) + euroTop).distinct().take(8)
        cups.addAll(generateCupBracket(CompetitionType.UCL, uclPool))

        // UEL
        val uelPool = (listOf(userClub.id) + euroTop.drop(6) + clubs.filter { it.leagueId == "tr" }.map { it.id }).distinct().take(8)
        cups.addAll(generateCupBracket(CompetitionType.UEL, uelPool))

        // UECL
        val ueclPool = (listOf(userClub.id) + euroTop.drop(12) + clubs.filter { it.leagueId in setOf("iq", "eg", "sa") }.map { it.id }).distinct().take(8)
        cups.addAll(generateCupBracket(CompetitionType.UECL, ueclPool))

        return cups
    }

    fun createNewCareer(managerName: String, userClubId: String): CareerState {
        val clubs = initialClubs()
        val allFixtures = WorldCatalog.leagues.flatMap { lg ->
            val ids = clubs.filter { it.leagueId == lg.id }.map { it.id }
            generateDoubleRoundRobinFixtures(ids, lg.id)
        }
        val maxDay = allFixtures.maxOfOrNull { it.matchday } ?: 10
        val userClub = clubs.firstOrNull { it.id == userClubId } ?: clubs.first()
        val initialNews = listOf(
            com.example.sm27.model.NewsItem(
                id = "news_welcome",
                dayNumber = 1,
                matchday = 1,
                category = com.example.sm27.model.NewsCategory.BOARD,
                headlineAr = "تعيين رسمي: ${managerName.ifBlank { "المدرب" }} يقود ${userClub.nameAr}",
                bodyAr = "مجلس الإدارة يمنحك ثقة كاملة وميزانية €${userClub.budgetM}M مع هدف المنافسة القوية في ${userClub.leagueName}."
            )
        )
        return CareerState(
            managerName = managerName.ifBlank { "المدرب" },
            userClubId = userClubId,
            seasonLabel = "2026/27",
            currentMatchday = 1,
            totalMatchdays = maxDay,
            clubs = clubs,
            fixtures = allFixtures,
            table = clubs.map { LeagueEntry(clubId = it.id) },
            freeAgents = buildFreeAgents(),
            cupFixtures = createAllCompetitions(clubs, userClubId),
            nationalTeams = buildNationalTeams(),
            newsFeed = initialNews,
            dataVersion = 4
        )
    }
}
