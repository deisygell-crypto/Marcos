package com.example.sm27.data

import com.example.sm27.model.AttackFocus
import com.example.sm27.model.BuildUpStyle
import com.example.sm27.model.CareerState
import com.example.sm27.model.Club
import com.example.sm27.model.CompetitionType
import com.example.sm27.model.CupFixture
import com.example.sm27.model.Fixture
import com.example.sm27.model.FormationType
import com.example.sm27.model.LeagueEntry
import com.example.sm27.model.Mentality
import com.example.sm27.model.NationalTeam
import com.example.sm27.model.PitchSlot
import com.example.sm27.model.PitchWidth
import com.example.sm27.model.Player
import com.example.sm27.model.PlayerPosition
import com.example.sm27.model.PositionGroup
import com.example.sm27.model.PressingStyle
import com.example.sm27.model.RunArrow
import com.example.sm27.model.RunArrowKind
import com.example.sm27.model.SquadTier
import com.example.sm27.model.TacticsConfig
import com.example.sm27.model.TempoStyle
import com.example.sm27.model.TrophyRecord
import org.json.JSONArray
import org.json.JSONObject

object CareerSerializer {
    fun encode(state: CareerState): String {
        val root = JSONObject()
        root.put("dataVersion", state.dataVersion)
        root.put("managerName", state.managerName)
        root.put("userClubId", state.userClubId)
        root.put("seasonLabel", state.seasonLabel)
        root.put("currentMatchday", state.currentMatchday)
        root.put("totalMatchdays", state.totalMatchdays)
        root.put("matchSpeedMultiplier", state.matchSpeedMultiplier)
        root.put("dayNumber", state.dayNumber)
        root.put("lastTrainingNote", state.lastTrainingNote)
        root.put("boardConfidence", state.boardConfidence)
        root.put("managerSalaryK", state.managerSalaryK)
        root.put("managerContractYears", state.managerContractYears)
        root.put("isSacked", state.isSacked)
        root.put("autoSkipGoalReplay", state.autoSkipGoalReplay)
        root.put("autoSkipVarReplay", state.autoSkipVarReplay)
        root.put("activeSaveSlot", state.activeSaveSlot)
        root.put("daysUntilNextMatch", state.daysUntilNextMatch)
        state.clubPresident?.let { pres ->
            root.put(
                "clubPresident",
                JSONObject()
                    .put("nameAr", pres.nameAr)
                    .put("titleAr", pres.titleAr)
                    .put("personality", pres.personality.name)
                    .put("patiencePct", pres.patiencePct)
                    .put("approvalPct", pres.approvalPct)
                    .put("objectiveAr", pres.objectiveAr)
                    .put("directiveAr", pres.directiveAr)
                    .put("pressureLevelAr", pres.pressureLevelAr)
            )
        }
        state.squadUnion?.let { u ->
            val uObj = JSONObject()
                .put("powerPct", u.powerPct)
                .put("unityPct", u.unityPct)
                .put("satisfactionPct", u.satisfactionPct)
                .put("captainName", u.captainName)
                .put("strikeRiskPct", u.strikeRiskPct)
                .put("resolvedCount", u.resolvedCount)
                .put("lastOutcomeAr", u.lastOutcomeAr)
            u.activeDemand?.let { d ->
                uObj.put(
                    "activeDemand",
                    JSONObject()
                        .put("id", d.id)
                        .put("titleAr", d.titleAr)
                        .put("bodyAr", d.bodyAr)
                        .put("category", d.category.name)
                        .put("affectedPlayerName", d.affectedPlayerName)
                        .put("acceptLabelAr", d.acceptLabelAr)
                        .put("rejectLabelAr", d.rejectLabelAr)
                        .put("costM", d.costM.toDouble())
                        .put("createdDay", d.createdDay)
                )
            }
            root.put("squadUnion", uObj)
        }
        val savedTacArr = JSONArray()
        state.savedTactics.forEach { st ->
            savedTacArr.put(
                JSONObject()
                    .put("id", st.id)
                    .put("nameAr", st.nameAr)
                    .put("ideaNotesAr", st.ideaNotesAr)
                    .put("tactics", encodeTactics(st.tactics))
            )
        }
        root.put("savedTactics", savedTacArr)
        root.put(
            "managerStats",
            JSONObject()
                .put("matches", state.managerStats.matches)
                .put("wins", state.managerStats.wins)
                .put("draws", state.managerStats.draws)
                .put("losses", state.managerStats.losses)
                .put("goalsFor", state.managerStats.goalsFor)
                .put("goalsAgainst", state.managerStats.goalsAgainst)
        )

        val offersArr = JSONArray()
        state.incomingOffers.forEach { o ->
            offersArr.put(
                JSONObject()
                    .put("id", o.id)
                    .put("playerId", o.playerId)
                    .put("playerName", o.playerName)
                    .put("fromClubId", o.fromClubId)
                    .put("fromClubName", o.fromClubName)
                    .put("type", o.type.name)
                    .put("feeM", o.feeM.toDouble())
                    .put("wageOfferK", o.wageOfferK)
                    .put("expiresMatchday", o.expiresMatchday)
            )
        }
        root.put("incomingOffers", offersArr)

        val jobsArr = JSONArray()
        state.jobOffers.forEach { j ->
            jobsArr.put(
                JSONObject()
                    .put("id", j.id)
                    .put("clubId", j.clubId)
                    .put("clubNameAr", j.clubNameAr)
                    .put("leagueNameAr", j.leagueNameAr)
                    .put("reputation", j.reputation)
                    .put("budgetM", j.budgetM.toDouble())
                    .put("salaryK", j.salaryK)
                    .put("contractYears", j.contractYears)
                    .put("objectiveAr", j.objectiveAr)
                    .put("primaryColorHex", j.primaryColorHex)
                    .put("secondaryColorHex", j.secondaryColorHex)
            )
        }
        root.put("jobOffers", jobsArr)

        val newsArr = JSONArray()
        state.newsFeed.forEach { n ->
            newsArr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("dayNumber", n.dayNumber)
                    .put("matchday", n.matchday)
                    .put("category", n.category.name)
                    .put("headlineAr", n.headlineAr)
                    .put("bodyAr", n.bodyAr)
            )
        }
        root.put("newsFeed", newsArr)

        val clubsArr = JSONArray()
        state.clubs.forEach { clubsArr.put(encodeClub(it)) }
        root.put("clubs", clubsArr)

        val fixturesArr = JSONArray()
        state.fixtures.forEach { f ->
            fixturesArr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("matchday", f.matchday)
                    .put("homeClubId", f.homeClubId)
                    .put("awayClubId", f.awayClubId)
                    .put("played", f.played)
                    .put("homeGoals", f.homeGoals)
                    .put("awayGoals", f.awayGoals)
                    .put("leagueId", f.leagueId)
            )
        }
        root.put("fixtures", fixturesArr)

        val tableArr = JSONArray()
        state.table.forEach { e ->
            val formArr = JSONArray()
            e.form.forEach { formArr.put(it) }
            tableArr.put(
                JSONObject()
                    .put("clubId", e.clubId)
                    .put("played", e.played)
                    .put("won", e.won)
                    .put("drawn", e.drawn)
                    .put("lost", e.lost)
                    .put("goalsFor", e.goalsFor)
                    .put("goalsAgainst", e.goalsAgainst)
                    .put("form", formArr)
            )
        }
        root.put("table", tableArr)

        val trophiesArr = JSONArray()
        state.trophies.forEach { t ->
            trophiesArr.put(
                JSONObject()
                    .put("season", t.season)
                    .put("titleAr", t.titleAr)
                    .put("clubNameAr", t.clubNameAr)
                    .put("points", t.points)
            )
        }
        root.put("trophies", trophiesArr)

        val freeArr = JSONArray()
        state.freeAgents.forEach { freeArr.put(encodePlayer(it)) }
        root.put("freeAgents", freeArr)

        val cupArr = JSONArray()
        state.cupFixtures.forEach { cf ->
            cupArr.put(
                JSONObject()
                    .put("id", cf.id)
                    .put("competition", cf.competition.name)
                    .put("roundLabelAr", cf.roundLabelAr)
                    .put("roundIndex", cf.roundIndex)
                    .put("homeClubId", cf.homeClubId)
                    .put("awayClubId", cf.awayClubId)
                    .put("played", cf.played)
                    .put("homeGoals", cf.homeGoals)
                    .put("awayGoals", cf.awayGoals)
                    .put("penaltyNote", cf.penaltyNote ?: "")
            )
        }
        root.put("cupFixtures", cupArr)

        val natArr = JSONArray()
        state.nationalTeams.forEach { nt ->
            val sq = JSONArray()
            nt.squad.forEach { sq.put(encodePlayer(it)) }
            natArr.put(
                JSONObject()
                    .put("id", nt.id)
                    .put("nameAr", nt.nameAr)
                    .put("shortCode", nt.shortCode)
                    .put("countryCode", nt.countryCode)
                    .put("regionLabelAr", nt.regionLabelAr)
                    .put("primaryColorHex", nt.primaryColorHex)
                    .put("secondaryColorHex", nt.secondaryColorHex)
                    .put("rating", nt.rating)
                    .put("squad", sq)
            )
        }
        root.put("nationalTeams", natArr)

        return root.toString()
    }

    private fun encodePlayer(p: Player): JSONObject = JSONObject()
        .put("id", p.id)
        .put("name", p.name)
        .put("shirtNumber", p.shirtNumber)
        .put("position", p.position.name)
        .put("age", p.age)
        .put("overall", p.overall)
        .put("potential", p.potential)
        .put("pace", p.pace)
        .put("shooting", p.shooting)
        .put("passing", p.passing)
        .put("dribbling", p.dribbling)
        .put("defending", p.defending)
        .put("physical", p.physical)
        .put("stamina", p.stamina)
        .put("morale", p.morale)
        .put("valueM", p.valueM.toDouble())
        .put("wageK", p.wageK)
        .put("seasonGoals", p.seasonGoals)
        .put("seasonAssists", p.seasonAssists)
        .put("seasonApps", p.seasonApps)
        .put("clubId", p.clubId)
        .put("nationality", p.nationality)
        .put("countryCode", p.countryCode)
        .put("faceSeed", p.faceSeed)
        .put("injuredWeeks", p.injuredWeeks)
        .put("injuredDays", p.injuredDays)
        .put("injuryReason", p.injuryReason)
        .put("devProgress", p.devProgress)
        .put("squadTier", p.squadTier.name)
        .put("contractYears", p.contractYears)
        .put("releaseClauseM", p.releaseClauseM.toDouble())
        .put("isOnLoan", p.isOnLoan)
        .put("loanFromClubId", p.loanFromClubId ?: "")
        .put("contractMood", p.contractMood)
        .put("stallingDemandWageK", p.stallingDemandWageK)
        .put("preContractClubId", p.preContractClubId ?: "")
        .put("tacticalRole", p.tacticalRole.name)
        .put("instruction", p.instruction.name)

    private fun encodeTactics(t: TacticsConfig): JSONObject {
        val customObj = JSONObject()
        t.customSlots.forEach { (idx, slot) ->
            customObj.put(
                idx.toString(),
                JSONObject()
                    .put("x", slot.x.toDouble())
                    .put("y", slot.y.toDouble())
                    .put("roleLabel", slot.roleLabel)
                    .put("preferredGroup", slot.preferredGroup.name)
            )
        }
        val arrowArr = JSONArray()
        t.runArrows.forEach { a ->
            arrowArr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("fromX", a.fromX.toDouble())
                    .put("fromY", a.fromY.toDouble())
                    .put("toX", a.toX.toDouble())
                    .put("toY", a.toY.toDouble())
                    .put("kind", a.kind.name)
            )
        }
        return JSONObject()
            .put("formation", t.formation.id)
            .put("mentality", t.mentality.name)
            .put("buildUp", t.buildUp.name)
            .put("pressing", t.pressing.name)
            .put("tempo", t.tempo.name)
            .put("width", t.width.name)
            .put("attackFocus", t.attackFocus.name)
            .put("lineHeight", t.lineHeight.name)
            .put("tackling", t.tackling.name)
            .put("attackApproach", t.attackApproach.name)
            .put("presetNameAr", t.presetNameAr ?: "")
            .put("ideaNotesAr", t.ideaNotesAr)
            .put("offsideTrap", t.offsideTrap)
            .put("counterAttack", t.counterAttack)
            .put("playOutFromBack", t.playOutFromBack)
            .put("customSlots", customObj)
            .put("runArrows", arrowArr)
    }

    private fun encodeClub(c: Club): JSONObject {
        val tactics = encodeTactics(c.tactics)

        val squadArr = JSONArray()
        c.squad.forEach { squadArr.put(encodePlayer(it)) }
        val u21Arr = JSONArray()
        c.academyU21.forEach { u21Arr.put(encodePlayer(it)) }
        val u19Arr = JSONArray()
        c.academyU19.forEach { u19Arr.put(encodePlayer(it)) }
        val startArr = JSONArray()
        c.startingIds.forEach { startArr.put(it) }

        return JSONObject()
            .put("id", c.id)
            .put("nameAr", c.nameAr)
            .put("shortCode", c.shortCode)
            .put("leagueName", c.leagueName)
            .put("leagueId", c.leagueId)
            .put("countryCode", c.countryCode)
            .put("managerNameAr", c.managerNameAr)
            .put("primaryColorHex", c.primaryColorHex)
            .put("secondaryColorHex", c.secondaryColorHex)
            .put("budgetM", c.budgetM.toDouble())
            .put("reputation", c.reputation)
            .put("stadiumName", c.stadiumName)
            .put("stadiumLevel", c.stadiumLevel)
            .put("trainingLevel", c.trainingLevel)
            .put("academyLevel", c.academyLevel)
            .put("medicalLevel", c.medicalLevel)
            .put("scoutingLevel", c.scoutingLevel)
            .put("sponsorLevel", c.sponsorLevel)
            .put(
                "honors",
                JSONObject()
                    .put("leagueTitles", c.honors.leagueTitles)
                    .put("uclTitles", c.honors.uclTitles)
                    .put("uelTitles", c.honors.uelTitles)
                    .put("domesticCups", c.honors.domesticCups)
            )
            .put("tactics", tactics)
            .put("squad", squadArr)
            .put("academyU21", u21Arr)
            .put("academyU19", u19Arr)
            .put("startingIds", startArr)
    }

    fun decode(json: String): CareerState? = runCatching {
        val root = JSONObject(json)
        if (root.optInt("dataVersion", 1) < 3) return null

        val clubsArr = root.getJSONArray("clubs")
        val clubs = (0 until clubsArr.length()).map { decodeClub(clubsArr.getJSONObject(it)) }

        val fixArr = root.getJSONArray("fixtures")
        val fixtures = (0 until fixArr.length()).map { i ->
            val o = fixArr.getJSONObject(i)
            Fixture(
                id = o.getString("id"),
                matchday = o.getInt("matchday"),
                homeClubId = o.getString("homeClubId"),
                awayClubId = o.getString("awayClubId"),
                played = o.optBoolean("played", false),
                homeGoals = o.optInt("homeGoals", 0),
                awayGoals = o.optInt("awayGoals", 0),
                leagueId = o.optString("leagueId", "epl")
            )
        }

        val tableArr = root.getJSONArray("table")
        val table = (0 until tableArr.length()).map { i ->
            val o = tableArr.getJSONObject(i)
            val formArr = o.optJSONArray("form") ?: JSONArray()
            val form = (0 until formArr.length()).map { formArr.getString(it) }
            LeagueEntry(
                clubId = o.getString("clubId"),
                played = o.optInt("played", 0),
                won = o.optInt("won", 0),
                drawn = o.optInt("drawn", 0),
                lost = o.optInt("lost", 0),
                goalsFor = o.optInt("goalsFor", 0),
                goalsAgainst = o.optInt("goalsAgainst", 0),
                form = form
            )
        }

        val trArr = root.optJSONArray("trophies") ?: JSONArray()
        val trophies = (0 until trArr.length()).map { i ->
            val o = trArr.getJSONObject(i)
            TrophyRecord(
                season = o.getString("season"),
                titleAr = o.getString("titleAr"),
                clubNameAr = o.getString("clubNameAr"),
                points = o.optInt("points", 0)
            )
        }

        val freeArr = root.optJSONArray("freeAgents") ?: JSONArray()
        val freeAgents = (0 until freeArr.length()).map { decodePlayer(freeArr.getJSONObject(it)) }

        val cupArr = root.optJSONArray("cupFixtures") ?: JSONArray()
        val cupFixtures = (0 until cupArr.length()).map { i ->
            val o = cupArr.getJSONObject(i)
            val note = o.optString("penaltyNote", "").ifBlank { null }
            CupFixture(
                id = o.getString("id"),
                competition = runCatching { CompetitionType.valueOf(o.getString("competition")) }.getOrDefault(CompetitionType.DOMESTIC_CUP),
                roundLabelAr = o.getString("roundLabelAr"),
                roundIndex = o.optInt("roundIndex", 0),
                homeClubId = o.getString("homeClubId"),
                awayClubId = o.getString("awayClubId"),
                played = o.optBoolean("played", false),
                homeGoals = o.optInt("homeGoals", 0),
                awayGoals = o.optInt("awayGoals", 0),
                penaltyNote = note
            )
        }

        val natArr = root.optJSONArray("nationalTeams") ?: JSONArray()
        val nationalTeams = (0 until natArr.length()).map { i ->
            val o = natArr.getJSONObject(i)
            val sq = o.optJSONArray("squad") ?: JSONArray()
            NationalTeam(
                id = o.getString("id"),
                nameAr = o.getString("nameAr"),
                shortCode = o.getString("shortCode"),
                countryCode = o.optString("countryCode", "INT"),
                regionLabelAr = o.optString("regionLabelAr", "دولي"),
                primaryColorHex = o.getLong("primaryColorHex"),
                secondaryColorHex = o.getLong("secondaryColorHex"),
                rating = o.optInt("rating", 80),
                squad = (0 until sq.length()).map { decodePlayer(sq.getJSONObject(it)) }
            )
        }

        val msObj = root.optJSONObject("managerStats")
        val managerStats = if (msObj != null) {
            com.example.sm27.model.ManagerStats(
                matches = msObj.optInt("matches", 0),
                wins = msObj.optInt("wins", 0),
                draws = msObj.optInt("draws", 0),
                losses = msObj.optInt("losses", 0),
                goalsFor = msObj.optInt("goalsFor", 0),
                goalsAgainst = msObj.optInt("goalsAgainst", 0)
            )
        } else com.example.sm27.model.ManagerStats()

        val inArr = root.optJSONArray("incomingOffers") ?: JSONArray()
        val incomingOffers = (0 until inArr.length()).map { i ->
            val o = inArr.getJSONObject(i)
            com.example.sm27.model.IncomingOffer(
                id = o.getString("id"),
                playerId = o.getString("playerId"),
                playerName = o.getString("playerName"),
                fromClubId = o.getString("fromClubId"),
                fromClubName = o.getString("fromClubName"),
                type = runCatching { com.example.sm27.model.OfferType.valueOf(o.getString("type")) }.getOrDefault(com.example.sm27.model.OfferType.TRANSFER_BID),
                feeM = o.optDouble("feeM", 10.0).toFloat(),
                wageOfferK = o.optInt("wageOfferK", 0),
                expiresMatchday = o.optInt("expiresMatchday", 2)
            )
        }

        val jobArr = root.optJSONArray("jobOffers") ?: JSONArray()
        val jobOffers = (0 until jobArr.length()).map { i ->
            val o = jobArr.getJSONObject(i)
            com.example.sm27.model.JobOffer(
                id = o.getString("id"),
                clubId = o.getString("clubId"),
                clubNameAr = o.getString("clubNameAr"),
                leagueNameAr = o.getString("leagueNameAr"),
                reputation = o.optInt("reputation", 75),
                budgetM = o.optDouble("budgetM", 25.0).toFloat(),
                salaryK = o.optInt("salaryK", 90),
                contractYears = o.optInt("contractYears", 3),
                objectiveAr = o.optString("objectiveAr", "المنافسة على اللقب"),
                primaryColorHex = o.optLong("primaryColorHex", 0xFF10E88A),
                secondaryColorHex = o.optLong("secondaryColorHex", 0xFFFFFFFF)
            )
        }

        val newsArr = root.optJSONArray("newsFeed") ?: JSONArray()
        val newsFeed = (0 until newsArr.length()).map { i ->
            val o = newsArr.getJSONObject(i)
            com.example.sm27.model.NewsItem(
                id = o.getString("id"),
                dayNumber = o.optInt("dayNumber", 1),
                matchday = o.optInt("matchday", 1),
                category = runCatching { com.example.sm27.model.NewsCategory.valueOf(o.getString("category")) }.getOrDefault(com.example.sm27.model.NewsCategory.MANAGER),
                headlineAr = o.optString("headlineAr", ""),
                bodyAr = o.optString("bodyAr", "")
            )
        }

        val presObj = root.optJSONObject("clubPresident")
        val clubPresident = presObj?.let { po ->
            com.example.sm27.model.ClubPresident(
                nameAr = po.optString("nameAr", "رئيس النادي"),
                titleAr = po.optString("titleAr", "رئيس النادي"),
                personality = runCatching { com.example.sm27.model.PresidentPersonality.valueOf(po.optString("personality", "AMBITION")) }
                    .getOrDefault(com.example.sm27.model.PresidentPersonality.AMBITION),
                patiencePct = po.optInt("patiencePct", 74),
                approvalPct = po.optInt("approvalPct", 78),
                objectiveAr = po.optString("objectiveAr", "إنهاء الموسم في المراكز المتقدمة"),
                directiveAr = po.optString("directiveAr", ""),
                pressureLevelAr = po.optString("pressureLevelAr", "متوسط")
            )
        }

        val uObj = root.optJSONObject("squadUnion")
        val squadUnion = uObj?.let { uo ->
            val dObj = uo.optJSONObject("activeDemand")
            val demand = dObj?.let { doj ->
                com.example.sm27.model.UnionDemand(
                    id = doj.optString("id", "dem_1"),
                    titleAr = doj.optString("titleAr", ""),
                    bodyAr = doj.optString("bodyAr", ""),
                    category = runCatching { com.example.sm27.model.UnionDemandCategory.valueOf(doj.optString("category", "MORALE")) }
                        .getOrDefault(com.example.sm27.model.UnionDemandCategory.MORALE),
                    affectedPlayerName = doj.optString("affectedPlayerName", ""),
                    acceptLabelAr = doj.optString("acceptLabelAr", "الموافقة"),
                    rejectLabelAr = doj.optString("rejectLabelAr", "الرفض"),
                    costM = doj.optDouble("costM", 0.0).toFloat(),
                    createdDay = doj.optInt("createdDay", 1)
                )
            }
            com.example.sm27.model.SquadUnionState(
                powerPct = uo.optInt("powerPct", 64),
                unityPct = uo.optInt("unityPct", 76),
                satisfactionPct = uo.optInt("satisfactionPct", 74),
                captainName = uo.optString("captainName", ""),
                strikeRiskPct = uo.optInt("strikeRiskPct", 12),
                activeDemand = demand,
                resolvedCount = uo.optInt("resolvedCount", 0),
                lastOutcomeAr = uo.optString("lastOutcomeAr", "")
            )
        }

        val savedTacArr = root.optJSONArray("savedTactics") ?: JSONArray()
        val savedTactics = (0 until savedTacArr.length()).mapNotNull { i ->
            val sto = savedTacArr.optJSONObject(i) ?: return@mapNotNull null
            val tObj = sto.optJSONObject("tactics") ?: return@mapNotNull null
            com.example.sm27.model.SavedTactic(
                id = sto.optString("id", "tac_$i"),
                nameAr = sto.optString("nameAr", "تكتيك مخصص"),
                ideaNotesAr = sto.optString("ideaNotesAr", ""),
                tactics = decodeTactics(tObj)
            )
        }

        CareerState(
            managerName = root.getString("managerName"),
            userClubId = root.getString("userClubId"),
            seasonLabel = root.optString("seasonLabel", "2026/27"),
            currentMatchday = root.optInt("currentMatchday", 1),
            totalMatchdays = root.optInt("totalMatchdays", 10),
            clubs = clubs,
            fixtures = fixtures,
            table = table,
            trophies = trophies,
            matchSpeedMultiplier = root.optInt("matchSpeedMultiplier", 2),
            freeAgents = freeAgents,
            cupFixtures = cupFixtures,
            nationalTeams = nationalTeams,
            managerStats = managerStats,
            dayNumber = root.optInt("dayNumber", 1),
            lastTrainingNote = root.optString("lastTrainingNote", "اختر الحصة التدريبية اليومية أو يوم راحة واستشفاء للاعبين."),
            boardConfidence = root.optInt("boardConfidence", 78),
            managerSalaryK = root.optInt("managerSalaryK", 85),
            managerContractYears = root.optInt("managerContractYears", 3),
            isSacked = root.optBoolean("isSacked", false),
            incomingOffers = incomingOffers,
            jobOffers = jobOffers,
            newsFeed = newsFeed,
            autoSkipGoalReplay = root.optBoolean("autoSkipGoalReplay", false),
            autoSkipVarReplay = root.optBoolean("autoSkipVarReplay", false),
            activeSaveSlot = root.optInt("activeSaveSlot", 1),
            savedTactics = savedTactics,
            clubPresident = clubPresident,
            squadUnion = squadUnion,
            daysUntilNextMatch = root.optInt("daysUntilNextMatch", 3),
            dataVersion = 5
        )
    }.getOrNull()

    private fun decodePlayer(p: JSONObject): Player = Player(
        id = p.getString("id"),
        name = p.getString("name"),
        shirtNumber = p.getInt("shirtNumber"),
        position = runCatching { PlayerPosition.valueOf(p.getString("position")) }.getOrDefault(PlayerPosition.CM),
        age = p.getInt("age"),
        overall = p.getInt("overall"),
        potential = p.getInt("potential"),
        pace = p.getInt("pace"),
        shooting = p.getInt("shooting"),
        passing = p.getInt("passing"),
        dribbling = p.getInt("dribbling"),
        defending = p.getInt("defending"),
        physical = p.getInt("physical"),
        stamina = p.optInt("stamina", 95),
        morale = p.optInt("morale", 82),
        valueM = p.optDouble("valueM", 10.0).toFloat(),
        wageK = p.optInt("wageK", 40),
        seasonGoals = p.optInt("seasonGoals", 0),
        seasonAssists = p.optInt("seasonAssists", 0),
        seasonApps = p.optInt("seasonApps", 0),
        clubId = p.getString("clubId"),
        nationality = p.optString("nationality", "دولي"),
        countryCode = p.optString("countryCode", "INT"),
        faceSeed = p.optInt("faceSeed", 0),
        injuredWeeks = p.optInt("injuredWeeks", 0),
        injuredDays = p.optInt("injuredDays", 0),
        injuryReason = p.optString("injuryReason", ""),
        devProgress = p.optInt("devProgress", 0),
        squadTier = runCatching { SquadTier.valueOf(p.optString("squadTier", "FIRST_TEAM")) }.getOrDefault(SquadTier.FIRST_TEAM),
        contractYears = p.optInt("contractYears", 1 + kotlin.math.abs(p.optString("id").hashCode()) % 4),
        releaseClauseM = p.optDouble("releaseClauseM", 0.0).toFloat(),
        isOnLoan = p.optBoolean("isOnLoan", false),
        loanFromClubId = p.optString("loanFromClubId", "").ifBlank { null },
        contractMood = p.optInt("contractMood", 0),
        stallingDemandWageK = p.optInt("stallingDemandWageK", 0),
        preContractClubId = p.optString("preContractClubId", "").ifBlank { null },
        tacticalRole = runCatching { com.example.sm27.model.PlayerRole.valueOf(p.optString("tacticalRole", "DEFAULT")) }.getOrDefault(com.example.sm27.model.PlayerRole.DEFAULT),
        instruction = runCatching { com.example.sm27.model.PlayerInstruction.valueOf(p.optString("instruction", "BALANCED")) }.getOrDefault(com.example.sm27.model.PlayerInstruction.BALANCED)
    )

    private fun decodeTactics(tObj: JSONObject): TacticsConfig {
        val customSlots = mutableMapOf<Int, PitchSlot>()
        val cObj = tObj.optJSONObject("customSlots")
        cObj?.keys()?.forEach { key ->
            val idx = key.toIntOrNull() ?: return@forEach
            val so = cObj.getJSONObject(key)
            customSlots[idx] = PitchSlot(
                x = so.optDouble("x", 0.5).toFloat(),
                y = so.optDouble("y", 0.5).toFloat(),
                roleLabel = so.optString("roleLabel", "CM"),
                preferredGroup = runCatching { PositionGroup.valueOf(so.optString("preferredGroup", "MIDFIELDER")) }
                    .getOrDefault(PositionGroup.MIDFIELDER)
            )
        }
        val arrowArr = tObj.optJSONArray("runArrows") ?: JSONArray()
        val runArrows = (0 until arrowArr.length()).map { i ->
            val a = arrowArr.getJSONObject(i)
            RunArrow(
                id = a.optString("id", "arr_$i"),
                fromX = a.optDouble("fromX", 0.5).toFloat(),
                fromY = a.optDouble("fromY", 0.6).toFloat(),
                toX = a.optDouble("toX", 0.5).toFloat(),
                toY = a.optDouble("toY", 0.3).toFloat(),
                kind = runCatching { RunArrowKind.valueOf(a.optString("kind", "ATTACK_RUN")) }.getOrDefault(RunArrowKind.ATTACK_RUN)
            )
        }

        return TacticsConfig(
            formation = FormationType.fromId(tObj.optString("formation", "4-3-3")),
            mentality = runCatching { Mentality.valueOf(tObj.getString("mentality")) }.getOrDefault(Mentality.BALANCED),
            buildUp = runCatching { BuildUpStyle.valueOf(tObj.getString("buildUp")) }.getOrDefault(BuildUpStyle.MIXED),
            pressing = runCatching { PressingStyle.valueOf(tObj.getString("pressing")) }.getOrDefault(PressingStyle.NORMAL),
            tempo = runCatching { TempoStyle.valueOf(tObj.getString("tempo")) }.getOrDefault(TempoStyle.NORMAL),
            width = runCatching { PitchWidth.valueOf(tObj.getString("width")) }.getOrDefault(PitchWidth.BALANCED),
            attackFocus = runCatching { AttackFocus.valueOf(tObj.getString("attackFocus")) }.getOrDefault(AttackFocus.BALANCED),
            lineHeight = runCatching { com.example.sm27.model.DefensiveLineHeight.valueOf(tObj.optString("lineHeight", "NORMAL")) }
                .getOrDefault(com.example.sm27.model.DefensiveLineHeight.NORMAL),
            tackling = runCatching { com.example.sm27.model.TacklingIntensity.valueOf(tObj.optString("tackling", "BALANCED")) }
                .getOrDefault(com.example.sm27.model.TacklingIntensity.BALANCED),
            attackApproach = runCatching { com.example.sm27.model.AttackApproach.valueOf(tObj.optString("attackApproach", "WORK_INTO_BOX")) }
                .getOrDefault(com.example.sm27.model.AttackApproach.WORK_INTO_BOX),
            presetNameAr = tObj.optString("presetNameAr", "").ifBlank { null },
            ideaNotesAr = tObj.optString("ideaNotesAr", ""),
            offsideTrap = tObj.optBoolean("offsideTrap", false),
            counterAttack = tObj.optBoolean("counterAttack", false),
            playOutFromBack = tObj.optBoolean("playOutFromBack", true),
            customSlots = customSlots,
            runArrows = runArrows
        )
    }

    private fun decodeClub(o: JSONObject): Club {
        val tactics = decodeTactics(o.getJSONObject("tactics"))

        val hObj = o.optJSONObject("honors")
        val honors = if (hObj != null) {
            com.example.sm27.model.ClubHonors(
                leagueTitles = hObj.optInt("leagueTitles", 0),
                uclTitles = hObj.optInt("uclTitles", 0),
                uelTitles = hObj.optInt("uelTitles", 0),
                domesticCups = hObj.optInt("domesticCups", 0)
            )
        } else ClubHonorsCatalog.honorsFor(o.getString("id"))

        val sqArr = o.getJSONArray("squad")
        val u21Arr = o.optJSONArray("academyU21") ?: JSONArray()
        val u19Arr = o.optJSONArray("academyU19") ?: JSONArray()
        val stArr = o.getJSONArray("startingIds")

        return Club(
            id = o.getString("id"),
            nameAr = o.getString("nameAr"),
            shortCode = o.getString("shortCode"),
            leagueName = o.getString("leagueName"),
            leagueId = o.optString("leagueId", "epl"),
            countryCode = o.optString("countryCode", "ENG"),
            managerNameAr = o.optString("managerNameAr", "").ifBlank { com.example.sm27.model.CoachCatalog.initialCoachFor(o.getString("id")) },
            primaryColorHex = o.getLong("primaryColorHex"),
            secondaryColorHex = o.getLong("secondaryColorHex"),
            budgetM = o.getDouble("budgetM").toFloat(),
            reputation = o.getInt("reputation"),
            stadiumName = o.getString("stadiumName"),
            stadiumLevel = o.optInt("stadiumLevel", 1),
            trainingLevel = o.optInt("trainingLevel", 1),
            academyLevel = o.optInt("academyLevel", 1),
            medicalLevel = o.optInt("medicalLevel", 1),
            scoutingLevel = o.optInt("scoutingLevel", 1),
            sponsorLevel = o.optInt("sponsorLevel", 1),
            honors = honors,
            tactics = tactics,
            squad = (0 until sqArr.length()).map { decodePlayer(sqArr.getJSONObject(it)) },
            academyU21 = (0 until u21Arr.length()).map { decodePlayer(u21Arr.getJSONObject(it)) },
            academyU19 = (0 until u19Arr.length()).map { decodePlayer(u19Arr.getJSONObject(it)) },
            startingIds = (0 until stArr.length()).map { stArr.getString(it) }
        )
    }
}
