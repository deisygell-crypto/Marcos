package com.example.sm27.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sm27.data.CareerRepository
import com.example.sm27.data.SeedData
import com.example.sm27.data.WorldCatalog
import com.example.sm27.engine.CareerWorldEngine
import com.example.sm27.engine.LiveMatchState
import com.example.sm27.engine.MatchEngine
import com.example.sm27.engine.MatchEvent
import com.example.sm27.engine.MatchEventType
import com.example.sm27.engine.QuickSimResult
import com.example.sm27.engine.RenewalOutcome
import com.example.sm27.model.CareerState
import com.example.sm27.model.Club
import com.example.sm27.model.CompetitionType
import com.example.sm27.model.CupFixture
import com.example.sm27.model.FacilityKind
import com.example.sm27.model.IncomingOffer
import com.example.sm27.model.InjurySeverity
import com.example.sm27.model.JobOffer
import com.example.sm27.model.LeagueEntry
import com.example.sm27.model.ManagerPreset
import com.example.sm27.model.NationalTeam
import com.example.sm27.model.NewsCategory
import com.example.sm27.model.NewsItem
import com.example.sm27.model.OfferType
import com.example.sm27.model.Player
import com.example.sm27.model.PlayerInstruction
import com.example.sm27.model.PlayerRole
import com.example.sm27.model.PresidencyCatalog
import com.example.sm27.model.RunArrow
import com.example.sm27.model.SavedTactic
import com.example.sm27.model.SaveSlotMeta
import com.example.sm27.model.SquadTier
import com.example.sm27.model.TacticsConfig
import com.example.sm27.model.TeamTalkOption
import com.example.sm27.model.TouchlineShout
import com.example.sm27.model.TrainingFocus
import com.example.sm27.model.TrophyRecord
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.random.Random

class Sm27ViewModel(
    private val careerRepo: CareerRepository
) : ViewModel() {

    private val _career = MutableStateFlow<CareerState?>(null)
    val career: StateFlow<CareerState?> = _career.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _liveMatch = MutableStateFlow<LiveMatchState?>(null)
    val liveMatch: StateFlow<LiveMatchState?> = _liveMatch.asStateFlow()

    private val _matchSpeed = MutableStateFlow(2)
    val matchSpeed: StateFlow<Int> = _matchSpeed.asStateFlow()

    private val _availableClubs = MutableStateFlow<List<Club>>(emptyList())
    val availableClubs: StateFlow<List<Club>> = _availableClubs.asStateFlow()

    val saveSlots: StateFlow<List<SaveSlotMeta>> = careerRepo.slotSummaries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private var matchLoopJob: Job? = null
    private var pendingSaveJob: Job? = null
    private var virtualMatchClubs: Pair<Club, Club>? = null // For National Team matches

    private val safeHandler = CoroutineExceptionHandler { _, _ ->
        _isLoading.value = false
    }

    fun activeUserClubForLiveMatch(fallback: Club): Club {
        val vPair = virtualMatchClubs
        val cur = _liveMatch.value ?: return fallback
        if (vPair != null) {
            return if (cur.homeClubId == vPair.first.id) vPair.first else vPair.second
        }
        return fallback
    }

    init {
        viewModelScope.launch(safeHandler) {
            val loaded = runCatching { careerRepo.loadCareer() }.getOrNull()
            if (loaded != null) {
                _career.value = loaded
                _matchSpeed.value = loaded.matchSpeedMultiplier
            } else {
                val seeded = withContext(Dispatchers.Default) {
                    runCatching { SeedData.initialClubs() }.getOrDefault(emptyList())
                }
                _availableClubs.value = seeded
            }
            _isLoading.value = false
        }
    }

    fun startNewCareer(managerName: String, clubId: String) {
        viewModelScope.launch(safeHandler) {
            _isLoading.value = true
            val fresh = withContext(Dispatchers.Default) {
                SeedData.createNewCareer(managerName, clubId)
            }
            _career.value = fresh
            _isLoading.value = false
            schedulePersist(fresh, immediate = true)
        }
    }

    fun resetCareer() {
        matchLoopJob?.cancel()
        pendingSaveJob?.cancel()
        _liveMatch.value = null
        virtualMatchClubs = null
        viewModelScope.launch(safeHandler) {
            _isLoading.value = true
            runCatching { careerRepo.deleteCareer() }
            val seeded = withContext(Dispatchers.Default) { SeedData.initialClubs() }
            _career.value = null
            _availableClubs.value = seeded
            _isLoading.value = false
        }
    }

    private fun schedulePersist(state: CareerState, immediate: Boolean = false) {
        pendingSaveJob?.cancel()
        pendingSaveJob = viewModelScope.launch(safeHandler) {
            if (!immediate) delay(450L)
            careerRepo.saveCareer(state, slotId = 0)
        }
    }

    private fun updateCareerAndPersist(debounce: Boolean = false, transform: (CareerState) -> CareerState) {
        val current = _career.value ?: return
        val updated = transform(current)
        _career.value = updated
        schedulePersist(updated, immediate = !debounce)
    }

    private fun updateCareerHeavyAsync(transform: (CareerState) -> CareerState) {
        val current = _career.value ?: return
        viewModelScope.launch(safeHandler) {
            _isLoading.value = true
            val updated = withContext(Dispatchers.Default) { transform(current) }
            _career.value = updated
            _isLoading.value = false
            schedulePersist(updated, immediate = true)
        }
    }

    // ---- MULTI-SLOT SAVE & LOAD ----

    fun saveToSlot(slotId: Int, onDone: (String) -> Unit) {
        val state = _career.value ?: return
        viewModelScope.launch {
            careerRepo.saveCareer(state, slotId = slotId)
            onDone(if (slotId == 0) "تم الحفظ السريع بنجاح!" else "تم حفظ المسيرة في الخانة $slotId بنجاح!")
        }
    }

    fun loadFromSlot(slotId: Int, onDone: (String) -> Unit) {
        matchLoopJob?.cancel()
        _liveMatch.value = null
        virtualMatchClubs = null
        viewModelScope.launch {
            val loaded = careerRepo.loadFromSlot(slotId)
            if (loaded != null) {
                _career.value = loaded
                _matchSpeed.value = loaded.matchSpeedMultiplier
                onDone("تم استرجاع المسيرة من نقطة الحفظ (${loaded.userClub.nameAr} • الجولة ${loaded.currentMatchday}).")
            } else {
                onDone("هذه الخانة فارغة حالياً.")
            }
        }
    }

    fun deleteSaveSlot(slotId: Int, onDone: (String) -> Unit) {
        viewModelScope.launch {
            careerRepo.deleteSlot(slotId)
            onDone("تم مسح خانة الحفظ $slotId.")
        }
    }

    // ---- VAR & REPLAY PREFERENCES ----

    fun setAutoSkipGoalReplay(skip: Boolean) {
        updateCareerAndPersist { it.copy(autoSkipGoalReplay = skip) }
    }

    fun setAutoSkipVarReplay(skip: Boolean) {
        updateCareerAndPersist { it.copy(autoSkipVarReplay = skip) }
    }

    fun dismissGoalReplay() {
        val cur = _liveMatch.value ?: return
        _liveMatch.value = cur.copy(goalBanner = null, goalReplayText = null)
    }

    fun resolveActiveVarNow() {
        val cur = _liveMatch.value ?: return
        if (cur.activeVar == null) return
        val vPair = virtualMatchClubs
        val next = if (vPair != null) {
            MatchEngine.resolveVarIncident(cur, vPair.first, vPair.second)
        } else {
            val state = _career.value ?: return
            val h = state.clubById(cur.homeClubId) ?: return
            val a = state.clubById(cur.awayClubId) ?: return
            MatchEngine.resolveVarIncident(cur, h, a)
        }
        _liveMatch.value = if (_career.value?.autoSkipGoalReplay == true) {
            next.copy(goalReplayText = null)
        } else next
    }

    // ---- INDIVIDUAL PLAYER TACTICAL ROLES & INSTRUCTIONS ----

    fun setPlayerTacticalRole(playerId: String, role: PlayerRole) {
        updateCareerAndPersist(debounce = true) { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id != state.userClubId) club else club.copy(
                    squad = club.squad.map { p -> if (p.id == playerId) p.copy(tacticalRole = role) else p }
                )
            })
        }
    }

    fun setPlayerInstruction(playerId: String, instruction: PlayerInstruction) {
        updateCareerAndPersist(debounce = true) { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id != state.userClubId) club else club.copy(
                    squad = club.squad.map { p -> if (p.id == playerId) p.copy(instruction = instruction) else p }
                )
            })
        }
    }

    // ---- TACTICS, CUSTOM BLUEPRINTS & DRAWING BOARD ----

    fun updateUserTactics(tactics: TacticsConfig) {
        updateCareerAndPersist(debounce = true) { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id == state.userClubId) {
                    val resetSlots = if (club.tactics.formation != tactics.formation) emptyMap() else tactics.customSlots
                    club.copy(tactics = tactics.copy(customSlots = resetSlots))
                } else club
            })
        }
    }

    fun saveCustomTactic(nameAr: String, ideaNotesAr: String): String {
        val state = _career.value ?: return ""
        val cleanName = nameAr.trim().ifBlank { "تكتيك مخصص ${state.savedTactics.size + 1}" }
        val cleanNotes = ideaNotesAr.trim()
        val tacticsCopy = state.userClub.tactics.copy(presetNameAr = cleanName, ideaNotesAr = cleanNotes)
        val saved = SavedTactic(
            id = "ct_${System.currentTimeMillis()}",
            nameAr = cleanName,
            ideaNotesAr = cleanNotes,
            tactics = tacticsCopy
        )
        updateCareerAndPersist { cur ->
            cur.copy(
                savedTactics = (listOf(saved) + cur.savedTactics).take(12),
                clubs = cur.clubs.map { c -> if (c.id == cur.userClubId) c.copy(tactics = tacticsCopy) else c }
            )
        }
        return "تم حفظ التكتيك «$cleanName» بكل مراكزه وأسهمه وأفكاره!"
    }

    fun loadCustomTactic(saved: SavedTactic): String {
        updateCareerAndPersist { cur ->
            cur.copy(clubs = cur.clubs.map { c ->
                if (c.id == cur.userClubId) c.copy(tactics = saved.tactics) else c
            })
        }
        return "تم تطبيق تكتيكك الخاص «${saved.nameAr}» (${saved.tactics.formation.label})!"
    }

    fun deleteCustomTactic(tacticId: String) {
        updateCareerAndPersist { cur ->
            cur.copy(savedTactics = cur.savedTactics.filterNot { it.id == tacticId })
        }
    }

    fun respondToUnionDemand(accept: Boolean): String {
        val state = _career.value ?: return ""
        val (nextState, msg) = CareerWorldEngine.applyUnionResponse(state, accept)
        _career.value = nextState
        schedulePersist(nextState, immediate = true)
        return msg
    }

    fun applyManagerPreset(preset: ManagerPreset) {
        updateCareerAndPersist { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id == state.userClubId) {
                    club.copy(tactics = preset.toTactics(keepArrows = club.tactics.runArrows))
                } else club
            })
        }
    }

    /**
     * Runs a daily training session or rest/recovery day.
     * Uncapped continuous growth up to 100 OVR for EVERY player strictly under age 33!
     * Stops development at age 33+. Real short/medium/long injuries with Medical Center protection.
     */
    fun runDailyTraining(focus: TrainingFocus): String {
        val state = _career.value ?: return ""
        val club = state.userClub
        val medProtection = (1f - (club.medicalLevel - 1) * 0.14f).coerceAtLeast(0.4f)
        val trainBoost = 1f + (club.trainingLevel - 1) * 0.22f
        val newlyInjured = mutableListOf<String>()
        var leveledUpCount = 0
        var healedCount = 0

        fun trainPlayer(p: Player): Player {
            // Heal existing injuries
            var injDays = p.injuredDays
            var injReason = p.injuryReason
            if (injDays > 0) {
                val recover = (1 + focus.healDaysBonus + (club.medicalLevel - 1)).coerceAtLeast(1)
                injDays = (injDays - recover).coerceAtLeast(0)
                if (injDays == 0) { injReason = ""; healedCount++ }
                return p.copy(
                    injuredDays = injDays,
                    injuryReason = injReason,
                    stamina = (p.stamina + 12 + club.medicalLevel * 2).coerceIn(50, 100)
                )
            }

            // Continuous development up to 100 OVR strictly while age < 33!
            var ovr = p.overall
            var dev = p.devProgress
            if (p.age < 33 && ovr < 100 && focus.devGain > 0) {
                val posBonus = when (focus) {
                    TrainingFocus.ATTACKING -> if (p.position.group == com.example.sm27.model.PositionGroup.ATTACKER || p.position.group == com.example.sm27.model.PositionGroup.MIDFIELDER) 1.3f else 0.7f
                    TrainingFocus.DEFENSIVE -> if (p.position.group == com.example.sm27.model.PositionGroup.DEFENDER || p.position.group == com.example.sm27.model.PositionGroup.GOALKEEPER) 1.3f else 0.7f
                    else -> 1.0f
                }
                val ageSpeed = if (p.age <= 22) 1.35f else if (p.age <= 27) 1.1f else 0.85f
                val gained = (focus.devGain * trainBoost * posBonus * ageSpeed).roundToInt()
                dev += gained
                while (dev >= 100 && ovr < 100) {
                    dev -= 100
                    ovr++
                    leveledUpCount++
                }
            }

            // Realistic short/medium/long injury check on strenuous sessions
            val risk = focus.injuryRiskPct * medProtection * (if (p.stamina < 72) 2.1f else 1f)
            if (Random.nextFloat() < risk && newlyInjured.size < 2 && p.squadTier == SquadTier.FIRST_TEAM) {
                val sevRoll = Random.nextFloat()
                val sev = when {
                    sevRoll < 0.62f -> InjurySeverity.MINOR
                    sevRoll < 0.90f -> InjurySeverity.MEDIUM
                    else -> InjurySeverity.LONG
                }
                injDays = Random.nextInt(sev.minDays, sev.maxDays + 1)
                injReason = sev.reasonsAr.random()
                newlyInjured.add("${p.name} ($injReason • $injDays يوم)")
            }

            return p.copy(
                overall = ovr.coerceAtMost(100),
                devProgress = if (ovr >= 100 || p.age >= 33) 0 else dev.coerceIn(0, 99),
                stamina = (p.stamina + focus.staminaDelta + if (focus == TrainingFocus.REST_RECOVERY) club.medicalLevel * 2 else 0).coerceIn(40, 100),
                morale = (p.morale + focus.moraleDelta).coerceIn(50, 100),
                injuredDays = injDays,
                injuryReason = injReason,
                pace = (p.pace + if (ovr > p.overall) 1 else 0).coerceAtMost(99),
                shooting = (p.shooting + if (ovr > p.overall) 1 else 0).coerceAtMost(99),
                passing = (p.passing + if (ovr > p.overall) 1 else 0).coerceAtMost(99),
                dribbling = (p.dribbling + if (ovr > p.overall) 1 else 0).coerceAtMost(99),
                defending = (p.defending + if (ovr > p.overall) 1 else 0).coerceAtMost(99),
                physical = (p.physical + if (ovr > p.overall) 1 else 0).coerceAtMost(99)
            )
        }

        val note = buildString {
            append("اليوم ${state.dayNumber}: ${focus.titleAr}")
            if (leveledUpCount > 0) append(" • تطوّر $leveledUpCount لاعب (+1 OVR)")
            if (healedCount > 0) append(" • تعافى $healedCount لاعب")
            if (newlyInjured.isNotEmpty()) append(" • إصابة: ${newlyInjured.joinToString("، ")}")
        }

        updateCareerAndPersist { cur ->
            val nextDaysLeft = (cur.daysUntilNextMatch - 1).coerceAtLeast(0)
            cur.copy(
                dayNumber = cur.dayNumber + 1,
                daysUntilNextMatch = nextDaysLeft,
                lastTrainingNote = note,
                clubs = cur.clubs.map { c ->
                    if (c.id != club.id) c else c.copy(
                        squad = c.squad.map(::trainPlayer),
                        academyU21 = c.academyU21.map(::trainPlayer),
                        academyU19 = c.academyU19.map(::trainPlayer)
                    )
                }
            )
        }
        return note
    }

    fun updateCustomSlotPosition(slotIndex: Int, x: Float, y: Float) {
        updateCareerAndPersist(debounce = true) { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id != state.userClubId) club else {
                    val base = club.tactics.slotFor(slotIndex)
                    val nextCustom = club.tactics.customSlots.toMutableMap()
                    nextCustom[slotIndex] = base.copy(x = x.coerceIn(0.08f, 0.92f), y = y.coerceIn(0.08f, 0.92f))
                    club.copy(tactics = club.tactics.copy(customSlots = nextCustom))
                }
            })
        }
    }

    fun addRunArrow(arrow: RunArrow) {
        updateCareerAndPersist { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id != state.userClubId) club else {
                    val trimmed = (club.tactics.runArrows + arrow).takeLast(10)
                    club.copy(tactics = club.tactics.copy(runArrows = trimmed))
                }
            })
        }
    }

    fun undoRunArrow() {
        updateCareerAndPersist { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id != state.userClubId) club else {
                    club.copy(tactics = club.tactics.copy(runArrows = club.tactics.runArrows.dropLast(1)))
                }
            })
        }
    }

    fun clearTacticalDrawings() {
        updateCareerAndPersist { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id != state.userClubId) club else {
                    club.copy(tactics = club.tactics.copy(runArrows = emptyList(), customSlots = emptyMap()))
                }
            })
        }
    }

    fun swapPlayers(playerAId: String, playerBId: String) {
        if (playerAId == playerBId) return
        updateCareerAndPersist { state ->
            state.copy(clubs = state.clubs.map { club ->
                if (club.id != state.userClubId) return@map club
                val startList = club.startingIds.toMutableList()
                val idxA = startList.indexOf(playerAId)
                val idxB = startList.indexOf(playerBId)
                when {
                    idxA >= 0 && idxB >= 0 -> {
                        val tmp = startList[idxA]; startList[idxA] = startList[idxB]; startList[idxB] = tmp
                    }
                    idxA >= 0 && idxB < 0 -> startList[idxA] = playerBId
                    idxB >= 0 && idxA < 0 -> startList[idxB] = playerAId
                }
                club.copy(startingIds = startList)
            })
        }
    }

    // ---- YOUTH ACADEMY (U21 / U19) ----

    fun promoteAcademyPlayer(playerId: String, tier: SquadTier): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        val club = state.userClub
        if (club.squad.size >= 26) {
            return Result.failure(IllegalStateException("الفريق الأول ممتلئ (26 لاعباً). بع أو أنزل لاعباً للأكاديمية."))
        }
        val pool = if (tier == SquadTier.U19) club.academyU19 else club.academyU21
        val prospect = pool.firstOrNull { it.id == playerId }
            ?: return Result.failure(IllegalStateException("لم يتم العثور على اللاعب."))

        val promoted = prospect.copy(squadTier = SquadTier.FIRST_TEAM, morale = 92)
        updateCareerAndPersist { cur ->
            cur.copy(clubs = cur.clubs.map { c ->
                if (c.id != club.id) c else {
                    c.copy(
                        squad = c.squad + promoted,
                        academyU19 = if (tier == SquadTier.U19) c.academyU19.filterNot { it.id == playerId } else c.academyU19,
                        academyU21 = if (tier == SquadTier.U21) c.academyU21.filterNot { it.id == playerId } else c.academyU21
                    )
                }
            })
        }
        return Result.success("تم تصعيد الموهبة ${prospect.name} إلى الفريق الأول!")
    }

    fun scoutNewProspect(tier: SquadTier): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        val club = state.userClub
        val cost = (2.5f - (club.scoutingLevel * 0.3f)).coerceAtLeast(0.8f)
        if (club.budgetM < cost) return Result.failure(IllegalStateException("الميزانية غير كافية (€${cost}M)."))
        val list = if (tier == SquadTier.U19) club.academyU19 else club.academyU21
        if (list.size >= 12) return Result.failure(IllegalStateException("قائمة ${tier.labelAr} ممتلئة (12 لاعباً)."))

        val prospect = SeedData.generateYouthProspect(club, tier, list.size + Random.nextInt(1, 50))
        updateCareerAndPersist { cur ->
            cur.copy(clubs = cur.clubs.map { c ->
                if (c.id != club.id) c else c.copy(
                    budgetM = ((c.budgetM - cost) * 10f).roundToInt() / 10f,
                    academyU19 = if (tier == SquadTier.U19) c.academyU19 + prospect else c.academyU19,
                    academyU21 = if (tier == SquadTier.U21) c.academyU21 + prospect else c.academyU21
                )
            })
        }
        return Result.success("تم اكتشاف ${prospect.name} (${prospect.overall}/${prospect.potential}) في ${tier.labelAr}!")
    }

    // ---- TRANSFER MARKET & FREE AGENTS ----

    fun buyPlayer(player: Player, customBidM: Float? = null): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة نشطة"))
        if (!state.transferWindow.isOpen) {
            return Result.failure(IllegalStateException("نافذة الانتقالات مغلقة حالياً! يمكنك التعاقد مع اللاعبين الأحرار أو الانتظار للشتاء."))
        }
        val userClub = state.userClub
        if (userClub.squad.size >= 26) {
            return Result.failure(IllegalStateException("وصلت للحد الأقصى للقائمة (26 لاعباً)."))
        }
        val discount = (1.05f - (userClub.scoutingLevel - 1) * 0.04f).coerceAtLeast(0.85f)
        val askingPrice = ((player.valueM * discount * 10f).roundToInt() / 10f).coerceAtLeast(0.5f)
        val offerPrice = customBidM?.let { ((it * 10f).roundToInt() / 10f).coerceAtLeast(0.2f) } ?: askingPrice
        if (userClub.budgetM < offerPrice) {
            return Result.failure(IllegalStateException("الميزانية غير كافية (المطلوب €${offerPrice}M)."))
        }
        val seller = state.clubById(player.clubId)
        if (seller != null && seller.squad.size <= 13) {
            return Result.failure(IllegalStateException("${seller.nameAr} يرفض البيع لقلة البدلاء."))
        }
        // Realistic seller valuation negotiation check if user bids below asking price
        if (offerPrice < askingPrice * 0.84f) {
            val counter = ((askingPrice * 0.96f * 10f).roundToInt() / 10f)
            return Result.failure(IllegalStateException("${seller?.nameAr ?: "النادي"} رفض العرض المنخفض (€${offerPrice}M) ويطالب بما لا يقل عن €${counter}M!"))
        }
        if (offerPrice < askingPrice * 0.95f && Random.nextFloat() < 0.45f) {
            return Result.failure(IllegalStateException("اقتربت الصفقة! ${seller?.nameAr ?: "النادي"} يطلب رفع العرض إلى €${askingPrice}M لإتمام البيع."))
        }

        val movedPlayer = player.copy(clubId = userClub.id, morale = 90, squadTier = SquadTier.FIRST_TEAM)
        updateCareerAndPersist { cur ->
            val newClubs = cur.clubs.map { club ->
                when (club.id) {
                    userClub.id -> club.copy(
                        budgetM = ((club.budgetM - offerPrice) * 10f).roundToInt() / 10f,
                        squad = club.squad + movedPlayer
                    )
                    player.clubId -> {
                        val remaining = club.squad.filterNot { it.id == player.id }
                        val newStart = club.startingIds.filterNot { it == player.id }.toMutableList()
                        while (newStart.size < 11 && remaining.any { it.id !in newStart }) {
                            newStart.add(remaining.first { it.id !in newStart }.id)
                        }
                        club.copy(
                            budgetM = ((club.budgetM + offerPrice) * 10f).roundToInt() / 10f,
                            squad = remaining,
                            startingIds = newStart
                        )
                    }
                    else -> club
                }
            }
            cur.copy(clubs = newClubs)
        }
        return Result.success("تم التعاقد مع ${player.name} مقابل €${offerPrice}M!")
    }

    fun signFreeAgent(player: Player): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        val userClub = state.userClub
        if (userClub.squad.size >= 26) {
            return Result.failure(IllegalStateException("وصلت للحد الأقصى للقائمة (26 لاعباً)."))
        }
        val moved = player.copy(clubId = userClub.id, morale = 91, valueM = (player.overall * 0.14f).roundToInt().toFloat())
        updateCareerAndPersist { cur ->
            cur.copy(
                freeAgents = cur.freeAgents.filterNot { it.id == player.id },
                clubs = cur.clubs.map { c -> if (c.id == userClub.id) c.copy(squad = c.squad + moved) else c }
            )
        }
        return Result.success("تم توقيع اللاعب الحر ${player.name} مجاناً!")
    }

    fun sellPlayer(player: Player): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة نشطة"))
        val userClub = state.userClub
        if (userClub.squad.size <= 13) {
            return Result.failure(IllegalStateException("لا يمكن البيع — يجب إبقاء 13 لاعباً على الأقل."))
        }
        val salePrice = ((player.valueM * 0.92f * 10f).roundToInt() / 10f).coerceAtLeast(0.5f)
        val buyer = state.clubs.filter { it.id != userClub.id && it.squad.size < 24 }.maxByOrNull { it.budgetM }
            ?: return Result.failure(IllegalStateException("لا يوجد عرض مناسب حالياً."))

        updateCareerAndPersist { cur ->
            cur.copy(clubs = cur.clubs.map { club ->
                when (club.id) {
                    userClub.id -> {
                        val remaining = club.squad.filterNot { it.id == player.id }
                        val newStart = club.startingIds.filterNot { it == player.id }.toMutableList()
                        while (newStart.size < 11 && remaining.any { it.id !in newStart }) {
                            newStart.add(remaining.first { it.id !in newStart }.id)
                        }
                        club.copy(
                            budgetM = ((club.budgetM + salePrice) * 10f).roundToInt() / 10f,
                            squad = remaining,
                            startingIds = newStart
                        )
                    }
                    buyer.id -> club.copy(squad = club.squad + player.copy(clubId = buyer.id))
                    else -> club
                }
            })
        }
        return Result.success("تم بيع ${player.name} إلى ${buyer.nameAr} مقابل €${salePrice}M!")
    }

    // ---- 2027 DEEP TRANSFERS: RELEASE CLAUSE, LOANS, CONTRACT RENEWALS & TAP-UPS ----

    fun payReleaseClause(player: Player): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة نشطة"))
        if (!state.transferWindow.isOpen) {
            return Result.failure(IllegalStateException("نافذة الانتقالات مغلقة — انتظر فتح السوق لكسر الشرط الجزائي."))
        }
        val userClub = state.userClub
        if (userClub.squad.size >= 26) {
            return Result.failure(IllegalStateException("القائمة ممتلئة (26 لاعباً)."))
        }
        val clause = player.effectiveReleaseClauseM
        if (userClub.budgetM < clause) {
            return Result.failure(IllegalStateException("الميزانية غير كافية لكسر الشرط الجزائي (€${clause}M)."))
        }
        val moved = player.copy(clubId = userClub.id, morale = 92, contractYears = 4, isOnLoan = false, loanFromClubId = null, squadTier = SquadTier.FIRST_TEAM)
        updateCareerAndPersist { cur ->
            val sellerName = cur.clubById(player.clubId)?.nameAr ?: "نادي سابق"
            cur.copy(
                clubs = cur.clubs.map { club ->
                    when (club.id) {
                        userClub.id -> club.copy(budgetM = ((club.budgetM - clause) * 10f).roundToInt() / 10f, squad = club.squad + moved)
                        player.clubId -> {
                            val rem = club.squad.filterNot { it.id == player.id }
                            val st = club.startingIds.filterNot { it == player.id }.toMutableList()
                            while (st.size < 11 && rem.any { it.id !in st }) st.add(rem.first { it.id !in st }.id)
                            club.copy(budgetM = ((club.budgetM + clause) * 10f).roundToInt() / 10f, squad = rem, startingIds = st)
                        }
                        else -> club
                    }
                },
                newsFeed = (listOf(
                    NewsItem("rc_${System.nanoTime()}", cur.dayNumber, cur.currentMatchday, NewsCategory.TRANSFER, "كسر شرط جزائي! ${userClub.nameAr} يخطف ${player.name}", "دفع النادي €${clause}M لإنهاء عقد اللاعب مع $sellerName فوراً.")
                ) + cur.newsFeed).take(30)
            )
        }
        return Result.success("تم كسر الشرط الجزائي والتعاقد مع ${player.name} مقابل €${clause}M!")
    }

    fun loanInPlayer(player: Player): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        if (!state.transferWindow.isOpen) return Result.failure(IllegalStateException("النافذة مغلقة — الإعارة متاحة في الصيف أو الشتاء."))
        val userClub = state.userClub
        if (userClub.squad.size >= 26) return Result.failure(IllegalStateException("القائمة ممتلئة (26 لاعباً)."))
        val loanFee = ((player.valueM * 0.14f) * 10f).roundToInt() / 10f
        if (userClub.budgetM < loanFee) return Result.failure(IllegalStateException("رسوم الإعارة €${loanFee}M غير متوفرة."))
        val loaned = player.copy(clubId = userClub.id, isOnLoan = true, loanFromClubId = player.clubId, contractYears = 1, morale = 86, squadTier = SquadTier.FIRST_TEAM)
        updateCareerAndPersist { cur ->
            val ownerName = cur.clubById(player.clubId)?.nameAr.orEmpty()
            cur.copy(
                clubs = cur.clubs.map { club ->
                    when (club.id) {
                        userClub.id -> club.copy(budgetM = ((club.budgetM - loanFee) * 10f).roundToInt() / 10f, squad = club.squad + loaned)
                        player.clubId -> {
                            val rem = club.squad.filterNot { it.id == player.id }
                            val st = club.startingIds.filterNot { it == player.id }.toMutableList()
                            while (st.size < 11 && rem.any { it.id !in st }) st.add(rem.first { it.id !in st }.id)
                            club.copy(budgetM = ((club.budgetM + loanFee) * 10f).roundToInt() / 10f, squad = rem, startingIds = st)
                        }
                        else -> club
                    }
                },
                newsFeed = (listOf(
                    NewsItem("loan_${System.nanoTime()}", cur.dayNumber, cur.currentMatchday, NewsCategory.TRANSFER, "إعارة لموسم: ${player.name} ينضم لـ ${userClub.nameAr}", "انتقال على سبيل الإعارة من $ownerName مقابل €${loanFee}M.")
                ) + cur.newsFeed).take(30)
            )
        }
        return Result.success("تمت استعارة ${player.name} لموسم واحد مقابل €${loanFee}M!")
    }

    fun renewPlayerContract(playerId: String, offeredWageK: Int, offeredYears: Int, offeredClauseM: Float, signOnBonusM: Float): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        val userClub = state.userClub
        val player = userClub.squad.firstOrNull { it.id == playerId } ?: return Result.failure(IllegalStateException("اللاعب غير موجود."))
        if (userClub.budgetM < signOnBonusM) return Result.failure(IllegalStateException("الميزانية لا تكفي لمكافأة التوقيع (€${signOnBonusM}M)."))

        return when (val outcome = CareerWorldEngine.evaluateRenewal(player, offeredWageK, offeredYears, offeredClauseM, signOnBonusM)) {
            is RenewalOutcome.Accepted -> {
                updateCareerAndPersist { cur ->
                    cur.copy(
                        clubs = cur.clubs.map { c ->
                            if (c.id != userClub.id) c else c.copy(
                                budgetM = ((c.budgetM - signOnBonusM) * 10f).roundToInt() / 10f,
                                squad = c.squad.map { p ->
                                    if (p.id != playerId) p else p.copy(
                                        wageK = offeredWageK,
                                        contractYears = offeredYears,
                                        releaseClauseM = offeredClauseM,
                                        contractMood = 1,
                                        stallingDemandWageK = 0,
                                        preContractClubId = null,
                                        morale = (p.morale + 8).coerceAtMost(100)
                                    )
                                }
                            )
                        },
                        incomingOffers = cur.incomingOffers.filterNot { it.playerId == playerId && it.type == OfferType.TAP_UP_WARNING },
                        newsFeed = (listOf(NewsItem("ren_${System.nanoTime()}", cur.dayNumber, cur.currentMatchday, NewsCategory.TRANSFER, "تجديد عقد رسمي: ${player.name}", outcome.messageAr)) + cur.newsFeed).take(30)
                    )
                }
                Result.success(outcome.messageAr)
            }
            is RenewalOutcome.Stalled -> {
                updateCareerAndPersist { cur ->
                    cur.copy(clubs = cur.clubs.map { c ->
                        if (c.id != userClub.id) c else c.copy(
                            squad = c.squad.map { p ->
                                if (p.id != playerId) p else p.copy(contractMood = -1, stallingDemandWageK = outcome.demandWageK, morale = (p.morale - 4).coerceAtLeast(50))
                            }
                        )
                    })
                }
                Result.failure(IllegalStateException(outcome.reasonAr))
            }
        }
    }

    fun approachPreContract(player: Player): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        if (player.contractYears > 1) {
            return Result.failure(IllegalStateException("يمكن التفاوض السري فقط مع لاعب يتبقى في عقده سنة واحدة أو أقل!"))
        }
        if (player.preContractClubId == state.userClubId) {
            return Result.failure(IllegalStateException("لقد اتفقت مسبقاً مع ${player.name} على الانضمام مجاناً!"))
        }
        val convinced = Random.nextFloat() < (0.55f + if (state.userClub.reputation >= (state.clubById(player.clubId)?.reputation ?: 70)) 0.25f else 0f)
        return if (convinced) {
            updateCareerAndPersist { cur ->
                cur.copy(
                    clubs = cur.clubs.map { c ->
                        if (c.id != player.clubId) c else c.copy(
                            squad = c.squad.map { p -> if (p.id == player.id) p.copy(preContractClubId = cur.userClubId, contractMood = -1) else p }
                        )
                    },
                    newsFeed = (listOf(NewsItem("bos_${System.nanoTime()}", cur.dayNumber, cur.currentMatchday, NewsCategory.TRANSFER, "اتفاق مبدئي مجاني! ${player.name} يرفض التجديد", "وافق اللاعب على الانضمام إلى ${cur.userClub.nameAr} مجاناً مع نهاية الموسم!")) + cur.newsFeed).take(30)
                )
            }
            Result.success("نجح الإقناع! ${player.name} سيمتنع عن التجديد وينضم إليك مجاناً بنهاية الموسم!")
        } else {
            Result.failure(IllegalStateException("${player.name} رفض التفاوض السري حالياً ويفضل انتظار عرض ناديه."))
        }
    }

    fun respondToIncomingOffer(offer: IncomingOffer, accept: Boolean): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        if (!accept) {
            updateCareerAndPersist { cur ->
                cur.copy(
                    incomingOffers = cur.incomingOffers.filterNot { it.id == offer.id },
                    clubs = if (offer.type == OfferType.TAP_UP_WARNING) cur.clubs.map { c ->
                        if (c.id != cur.userClubId) c else c.copy(squad = c.squad.map { p -> if (p.id == offer.playerId) p.copy(contractMood = -1) else p })
                    } else cur.clubs
                )
            }
            return Result.success("تم رفض عرض ${offer.fromClubName} — يُنصح بتجديد عقد ${offer.playerName} لتأمينه.")
        }

        val player = state.userClub.squad.firstOrNull { it.id == offer.playerId }
            ?: return Result.failure(IllegalStateException("اللاعب لم يعد في القائمة."))
        if (state.userClub.squad.size <= 13 && offer.type != OfferType.TAP_UP_WARNING) {
            return Result.failure(IllegalStateException("لا يمكن البيع — يجب إبقاء 13 لاعباً على الأقل."))
        }
        if (offer.type == OfferType.TAP_UP_WARNING) {
            updateCareerAndPersist { cur -> cur.copy(incomingOffers = cur.incomingOffers.filterNot { it.id == offer.id }) }
            return Result.success("حذارِ! ${offer.playerName} ينتظر نهاية عقده للرحيل مجاناً — افتح التفاوض لتمديده فوراً.")
        }

        updateCareerAndPersist { cur ->
            val rem = cur.userClub.squad.filterNot { it.id == offer.playerId }
            val newStart = cur.userClub.startingIds.filterNot { it == offer.playerId }.toMutableList()
            while (newStart.size < 11 && rem.any { it.id !in newStart }) newStart.add(rem.first { it.id !in newStart }.id)
            cur.copy(
                incomingOffers = cur.incomingOffers.filterNot { it.id == offer.id },
                clubs = cur.clubs.map { club ->
                    when (club.id) {
                        cur.userClubId -> club.copy(budgetM = ((club.budgetM + offer.feeM) * 10f).roundToInt() / 10f, squad = rem, startingIds = newStart)
                        offer.fromClubId -> club.copy(squad = club.squad + player.copy(clubId = offer.fromClubId, isOnLoan = offer.type == OfferType.LOAN_BID, loanFromClubId = if (offer.type == OfferType.LOAN_BID) cur.userClubId else null))
                        else -> club
                    }
                },
                newsFeed = (listOf(NewsItem("acc_${System.nanoTime()}", cur.dayNumber, cur.currentMatchday, NewsCategory.TRANSFER, "${offer.type.labelAr}: ${player.name} إلى ${offer.fromClubName}", "قيمة الصفقة €${offer.feeM}M.")) + cur.newsFeed).take(30)
            )
        }
        return Result.success("تم قبول عرض ${offer.fromClubName} مقابل €${offer.feeM}M!")
    }

    // ---- MANAGER JOB MARKET & OFFERS ----

    fun acceptJobOffer(offer: JobOffer): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        updateCareerHeavyAsync { cur ->
            val nextClubs = cur.clubs.map { c ->
                when (c.id) {
                    offer.clubId -> c.copy(managerNameAr = cur.managerName)
                    cur.userClubId -> c.copy(managerNameAr = com.example.sm27.model.CoachCatalog.replacementCoach(cur.managerName))
                    else -> c
                }
            }
            val newClub = nextClubs.firstOrNull { it.id == offer.clubId } ?: nextClubs.first()
            cur.copy(
                userClubId = offer.clubId,
                clubs = nextClubs,
                boardConfidence = 84,
                managerSalaryK = offer.salaryK,
                managerContractYears = offer.contractYears,
                isSacked = false,
                incomingOffers = emptyList(),
                jobOffers = cur.jobOffers.filterNot { it.id == offer.id },
                cupFixtures = SeedData.createAllCompetitions(nextClubs, offer.clubId),
                clubPresident = PresidencyCatalog.buildForClub(newClub),
                squadUnion = PresidencyCatalog.buildInitialUnion(newClub),
                daysUntilNextMatch = 3,
                newsFeed = (listOf(NewsItem("move_${System.nanoTime()}", cur.dayNumber, cur.currentMatchday, NewsCategory.MANAGER, "تعيين رسمي: ${cur.managerName} مدرباً لـ ${offer.clubNameAr}!", "راتب €${offer.salaryK}K أسبوعياً بعقد ${offer.contractYears} سنوات • الهدف: ${offer.objectiveAr}")) + cur.newsFeed).take(30)
            )
        }
        return Result.success("مبروك! توليت تدريب ${offer.clubNameAr} بعقد €${offer.salaryK}K أسبوعياً!")
    }

    fun rejectJobOffer(offer: JobOffer) {
        updateCareerAndPersist { cur -> cur.copy(jobOffers = cur.jobOffers.filterNot { it.id == offer.id }) }
    }

    fun requestJobOffers(): String {
        val state = _career.value ?: return ""
        val offer = CareerWorldEngine.generateScoutedJobOffer(state) ?: return "لا توجد أندية باحثة عن مدرب حالياً."
        updateCareerAndPersist { cur -> cur.copy(jobOffers = (listOf(offer) + cur.jobOffers).take(6)) }
        return "وصل عرض جديد من ${offer.clubNameAr} (${offer.leagueNameAr})!"
    }

    // ---- 6-FACILITY CLUB CAMPUS ----

    fun upgradeFacility(kind: FacilityKind): Result<String> {
        val state = _career.value ?: return Result.failure(IllegalStateException("لا توجد مسيرة"))
        val club = state.userClub
        val currentLevel = when (kind) {
            FacilityKind.STADIUM -> club.stadiumLevel
            FacilityKind.TRAINING -> club.trainingLevel
            FacilityKind.ACADEMY -> club.academyLevel
            FacilityKind.MEDICAL -> club.medicalLevel
            FacilityKind.SCOUTING -> club.scoutingLevel
            FacilityKind.SPONSOR -> club.sponsorLevel
        }
        if (currentLevel >= 5) return Result.failure(IllegalStateException("وصلت للمستوى الأقصى (5)."))
        val cost = kind.costForLevel(currentLevel)
        if (club.budgetM < cost) return Result.failure(IllegalStateException("الميزانية غير كافية (€${cost}M)."))

        updateCareerAndPersist { cur ->
            cur.copy(clubs = cur.clubs.map { c ->
                if (c.id != club.id) c else when (kind) {
                    FacilityKind.STADIUM -> c.copy(budgetM = ((c.budgetM - cost) * 10f).roundToInt() / 10f, stadiumLevel = c.stadiumLevel + 1)
                    FacilityKind.TRAINING -> c.copy(budgetM = ((c.budgetM - cost) * 10f).roundToInt() / 10f, trainingLevel = c.trainingLevel + 1)
                    FacilityKind.ACADEMY -> c.copy(budgetM = ((c.budgetM - cost) * 10f).roundToInt() / 10f, academyLevel = c.academyLevel + 1)
                    FacilityKind.MEDICAL -> c.copy(budgetM = ((c.budgetM - cost) * 10f).roundToInt() / 10f, medicalLevel = c.medicalLevel + 1)
                    FacilityKind.SCOUTING -> c.copy(budgetM = ((c.budgetM - cost) * 10f).roundToInt() / 10f, scoutingLevel = c.scoutingLevel + 1)
                    FacilityKind.SPONSOR -> c.copy(budgetM = ((c.budgetM - cost) * 10f).roundToInt() / 10f, sponsorLevel = c.sponsorLevel + 1)
                }
            })
        }
        return Result.success("تم تطوير ${kind.titleAr} إلى المستوى ${currentLevel + 1}!")
    }

    // ---- LIVE MATCHES (LEAGUE, CUP, UCL/UEL/UECL, INTERNATIONAL) ----

    fun startNextMatch() {
        val state = _career.value ?: return
        val fixture = state.nextUserFixture ?: return
        val home = state.clubById(fixture.homeClubId) ?: return
        val away = state.clubById(fixture.awayClubId) ?: return

        virtualMatchClubs = null
        matchLoopJob?.cancel()
        _liveMatch.value = MatchEngine.createInitialState(fixture.id, home, away, CompetitionType.LEAGUE, "الجولة ${fixture.matchday}")
        launchMatchTicker()
    }

    fun startCupMatch(cupFixture: CupFixture) {
        val state = _career.value ?: return
        val home = state.clubById(cupFixture.homeClubId) ?: return
        val away = state.clubById(cupFixture.awayClubId) ?: return

        virtualMatchClubs = null
        matchLoopJob?.cancel()
        _liveMatch.value = MatchEngine.createInitialState(
            cupFixture.id, home, away, cupFixture.competition, cupFixture.roundLabelAr
        )
        launchMatchTicker()
    }

    fun startInternationalMatch(homeTeam: NationalTeam, awayTeam: NationalTeam) {
        val hClub = nationalToClub(homeTeam)
        val aClub = nationalToClub(awayTeam)
        virtualMatchClubs = hClub to aClub
        matchLoopJob?.cancel()
        _liveMatch.value = MatchEngine.createInitialState(
            "intl_${homeTeam.id}_${awayTeam.id}_${System.currentTimeMillis()}",
            hClub, aClub, CompetitionType.INTERNATIONAL, "بطولة المنتخبات"
        )
        launchMatchTicker()
    }

    private fun nationalToClub(nt: NationalTeam): Club = Club(
        id = nt.id,
        nameAr = nt.nameAr,
        shortCode = nt.shortCode,
        leagueName = nt.regionLabelAr,
        primaryColorHex = nt.primaryColorHex,
        secondaryColorHex = nt.secondaryColorHex,
        budgetM = 0f,
        reputation = nt.rating,
        stadiumName = "الملعب الدولي",
        leagueId = "intl",
        countryCode = nt.countryCode,
        squad = nt.squad,
        startingIds = nt.squad.take(11).map { it.id }
    )

    fun setMatchSpeed(speed: Int) {
        _matchSpeed.value = speed.coerceIn(1, 8)
        updateCareerAndPersist { it.copy(matchSpeedMultiplier = _matchSpeed.value) }
    }

    fun skipCurrentLiveMatch() {
        val cur = _liveMatch.value ?: return
        if (cur.isFinished) return
        matchLoopJob?.cancel()
        val vPair = virtualMatchClubs
        val finished = if (vPair != null) {
            MatchEngine.skipToFullTime(cur, vPair.first, vPair.second, vPair.first.id)
        } else {
            val state = _career.value ?: return
            val home = state.clubById(cur.homeClubId) ?: return
            val away = state.clubById(cur.awayClubId) ?: return
            MatchEngine.skipToFullTime(cur, home, away, state.userClubId)
        }
        _liveMatch.value = finished
    }

    fun quickSkipNextMatch() {
        val state = _career.value ?: return
        val fixture = state.nextUserFixture ?: return
        val home = state.clubById(fixture.homeClubId) ?: return
        val away = state.clubById(fixture.awayClubId) ?: return
        val init = MatchEngine.createInitialState(fixture.id, home, away, CompetitionType.LEAGUE, "الجولة ${fixture.matchday}")
        val finished = MatchEngine.skipToFullTime(init, home, away, state.userClubId)
        _liveMatch.value = finished
        finishLiveMatchAndAdvance()
    }

    fun toggleMatchPause() {
        val cur = _liveMatch.value ?: return
        if (cur.isFinished || cur.isHalfTime) return
        _liveMatch.value = cur.copy(isPaused = !cur.isPaused)
    }

    fun applyHalfTimeTalk(talk: TeamTalkOption) {
        val cur = _liveMatch.value ?: return
        val state = _career.value
        val userIsHome = virtualMatchClubs != null || cur.homeClubId == state?.userClubId
        _liveMatch.value = MatchEngine.applyTeamTalk(cur, talk, userIsHome)
    }

    fun resumeSecondHalf() {
        val cur = _liveMatch.value ?: return
        _liveMatch.value = cur.copy(isHalfTime = false, isPaused = false, halfTimeDone = true)
    }

    fun triggerShout(shout: TouchlineShout) {
        val cur = _liveMatch.value ?: return
        if (cur.isFinished) return
        val state = _career.value
        val userIsHome = virtualMatchClubs != null || cur.homeClubId == state?.userClubId
        val evt = MatchEvent(
            id = (cur.events.maxOfOrNull { it.id } ?: 0) + 1,
            minute = cur.minute,
            type = MatchEventType.SHOUT,
            isHome = userIsHome,
            textAr = shout.commentaryAr
        )
        _liveMatch.value = cur.copy(
            activeShout = shout,
            shoutMinutesLeft = 8,
            events = (listOf(evt) + cur.events).take(40)
        )
    }

    fun updateLiveTactics(newTactics: TacticsConfig) {
        val cur = _liveMatch.value ?: return
        val state = _career.value
        val userIsHome = virtualMatchClubs != null || cur.homeClubId == state?.userClubId
        val nextEvt = MatchEvent(
            id = (cur.events.maxOfOrNull { it.id } ?: 0) + 1,
            minute = cur.minute,
            type = MatchEventType.TACTIC,
            isHome = userIsHome,
            textAr = "تعديل تكتيكي: ${newTactics.formation.label} • ${newTactics.mentality.labelAr} • ${newTactics.pressing.labelAr}"
        )
        _liveMatch.value = if (userIsHome) {
            cur.copy(homeTactics = newTactics, events = (listOf(nextEvt) + cur.events).take(40))
        } else {
            cur.copy(awayTactics = newTactics, events = (listOf(nextEvt) + cur.events).take(40))
        }
    }

    fun makeLiveSubstitution(outPlayerId: String, inPlayerId: String): Boolean {
        val cur = _liveMatch.value ?: return false
        val state = _career.value ?: return false
        if (cur.isFinished) return false
        val userClub = virtualMatchClubs?.first ?: state.userClub
        val userIsHome = cur.homeClubId == userClub.id
        val subsUsed = if (userIsHome) cur.homeSubsUsed else cur.awaySubsUsed
        if (subsUsed >= 5) return false
        val lineup = (if (userIsHome) cur.homeLineupIds else cur.awayLineupIds).toMutableList()
        val idx = lineup.indexOf(outPlayerId)
        if (idx < 0 || inPlayerId in lineup) return false
        lineup[idx] = inPlayerId

        val outP = userClub.squad.firstOrNull { it.id == outPlayerId }
        val inP = userClub.squad.firstOrNull { it.id == inPlayerId }
        val evt = MatchEvent(
            id = (cur.events.maxOfOrNull { it.id } ?: 0) + 1,
            minute = cur.minute,
            type = MatchEventType.SUB,
            isHome = userIsHome,
            textAr = "تبديل لـ ${userClub.nameAr}: دخول ${inP?.name.orEmpty()} وخروج ${outP?.name.orEmpty()}."
        )
        _liveMatch.value = if (userIsHome) {
            cur.copy(homeLineupIds = lineup, homeSubsUsed = cur.homeSubsUsed + 1, events = (listOf(evt) + cur.events).take(40))
        } else {
            cur.copy(awayLineupIds = lineup, awaySubsUsed = cur.awaySubsUsed + 1, events = (listOf(evt) + cur.events).take(40))
        }
        return true
    }

    private fun launchMatchTicker() {
        matchLoopJob?.cancel()
        matchLoopJob = viewModelScope.launch {
            while (true) {
                val cur = _liveMatch.value ?: break
                if (cur.isFinished) break
                val delayMs = when (_matchSpeed.value) {
                    1 -> 850L
                    2 -> 420L
                    4 -> 200L
                    6 -> 115L
                    else -> 55L // x8 blazing fast!
                }
                delay(delayMs)
                val latest = _liveMatch.value ?: break
                if (latest.isPaused || latest.isFinished) continue

                // Handle VAR Room check: pause briefly for replay if user wants replays, otherwise resolve immediately!
                if (latest.activeVar != null) {
                    val skipVar = _career.value?.autoSkipVarReplay == true
                    if (!skipVar) {
                        delay(2600L)
                        val afterWait = _liveMatch.value ?: break
                        if (afterWait.activeVar == null || afterWait.isFinished) continue
                    }
                    resolveActiveVarNow()
                    continue
                }

                // Clear goal replay banner smoothly if goal replays are skipped or after display
                val curCleaned = if (latest.goalReplayText != null && _career.value?.autoSkipGoalReplay == true) {
                    latest.copy(goalReplayText = null)
                } else latest

                val vPair = virtualMatchClubs
                if (vPair != null) {
                    _liveMatch.value = MatchEngine.stepMinute(curCleaned, vPair.first, vPair.second, vPair.first.id)
                } else {
                    val state = _career.value ?: break
                    val home = state.clubById(curCleaned.homeClubId) ?: break
                    val away = state.clubById(curCleaned.awayClubId) ?: break
                    _liveMatch.value = MatchEngine.stepMinute(curCleaned, home, away, state.userClubId)
                }
            }
        }
    }

    fun finishLiveMatchAndAdvance() {
        val finished = _liveMatch.value ?: return
        matchLoopJob?.cancel()
        _liveMatch.value = null

        if (finished.competition == CompetitionType.INTERNATIONAL) {
            virtualMatchClubs = null
            return
        }

        if (finished.competition != CompetitionType.LEAGUE) {
            advanceCupFixture(finished)
            return
        }

        updateCareerHeavyAsync { state ->
            val currentDayFixtures = state.fixtures.filter { it.matchday == state.currentMatchday && !it.played }
            val results = mutableListOf<QuickSimResult>()

            currentDayFixtures.forEach { fix ->
                if (fix.id == finished.fixtureId) {
                    results.add(
                        QuickSimResult(
                            fixture = fix.copy(played = true, homeGoals = finished.homeGoals, awayGoals = finished.awayGoals),
                            homeScorerIds = finished.homeScorers.flatMap { (id, c) -> List(c) { id } },
                            homeAssistIds = finished.homeAssists.flatMap { (id, c) -> List(c) { id } },
                            awayScorerIds = finished.awayScorers.flatMap { (id, c) -> List(c) { id } },
                            awayAssistIds = finished.awayAssists.flatMap { (id, c) -> List(c) { id } }
                        )
                    )
                } else {
                    val h = state.clubById(fix.homeClubId)
                    val a = state.clubById(fix.awayClubId)
                    if (h != null && a != null) results.add(MatchEngine.quickSimulateFixture(fix, h, a))
                }
            }

            val playedMap = results.associateBy { it.fixture.id }
            val newFixtures = state.fixtures.map { playedMap[it.id]?.fixture ?: it }

            val tableMap = state.table.associateBy { it.clubId }.toMutableMap()
            val goalCounter = mutableMapOf<String, Int>()
            val assistCounter = mutableMapOf<String, Int>()
            results.forEach { res ->
                val f = res.fixture
                tableMap[f.homeClubId] = applyResult(tableMap[f.homeClubId] ?: LeagueEntry(f.homeClubId), f.homeGoals, f.awayGoals)
                tableMap[f.awayClubId] = applyResult(tableMap[f.awayClubId] ?: LeagueEntry(f.awayClubId), f.awayGoals, f.homeGoals)
                res.homeScorerIds.forEach { goalCounter[it] = (goalCounter[it] ?: 0) + 1 }
                res.awayScorerIds.forEach { goalCounter[it] = (goalCounter[it] ?: 0) + 1 }
                res.homeAssistIds.forEach { assistCounter[it] = (assistCounter[it] ?: 0) + 1 }
                res.awayAssistIds.forEach { assistCounter[it] = (assistCounter[it] ?: 0) + 1 }
            }

            val updatedClubs = state.clubs.map { club ->
                val isUser = club.id == state.userClubId
                val matchdayBonus = if (isUser) (1.2f + club.stadiumLevel * 0.9f + club.sponsorLevel * 0.8f) else 0.7f
                val staminaRecovery = 3 + club.medicalLevel * 2
                val trainGrow = if (isUser && state.currentMatchday % 4 == 0 && club.trainingLevel >= 2) 1 else 0
                val youthGrow = if (isUser && state.currentMatchday % 3 == 0 && club.academyLevel >= 2) 1 else 0

                val updatedSquad = club.squad.map { p ->
                    val gAdd = goalCounter[p.id] ?: 0
                    val aAdd = assistCounter[p.id] ?: 0
                    val isStarter = p.id in club.startingIds
                    // Heal 3 days on matchday progression
                    val nextInjDays = (p.injuredDays - (2 + club.medicalLevel)).coerceAtLeast(0)
                    // Uncapped development up to 100 OVR strictly while age < 33!
                    var nextOvr = p.overall
                    var nextDev = p.devProgress
                    if (isUser && p.age < 33 && nextOvr < 100) {
                        val baseGain = (12 + club.trainingLevel * 4 + if (isStarter) 6 else 2)
                        nextDev += baseGain
                        while (nextDev >= 100 && nextOvr < 100) {
                            nextDev -= 100
                            nextOvr++
                        }
                    }
                    p.copy(
                        overall = nextOvr.coerceAtMost(100),
                        devProgress = if (nextOvr >= 100 || p.age >= 33) 0 else nextDev.coerceIn(0, 99),
                        seasonGoals = p.seasonGoals + gAdd,
                        seasonAssists = p.seasonAssists + aAdd,
                        seasonApps = p.seasonApps + if (isStarter) 1 else 0,
                        stamina = (p.stamina + staminaRecovery - if (isStarter) 5 else 0).coerceIn(50, 100),
                        morale = (p.morale + if (gAdd > 0) 3 else 0).coerceIn(60, 99),
                        injuredDays = nextInjDays,
                        injuryReason = if (nextInjDays == 0) "" else p.injuryReason
                    )
                }
                val isChamp = nextDayCheck(state, tableMap, club.id)
                club.copy(
                    budgetM = ((club.budgetM + matchdayBonus) * 10f).roundToInt() / 10f,
                    honors = if (isChamp) club.honors.copy(leagueTitles = club.honors.leagueTitles + 1) else club.honors,
                    squad = updatedSquad,
                    academyU21 = club.academyU21.map { p ->
                        if (p.age >= 33 || p.overall >= 100) p else {
                            var dev = p.devProgress + 16 + club.academyLevel * 4
                            var o = p.overall
                            while (dev >= 100 && o < 100) { dev -= 100; o++ }
                            p.copy(overall = o, devProgress = dev.coerceIn(0, 99))
                        }
                    },
                    academyU19 = club.academyU19.map { p ->
                        if (p.age >= 33 || p.overall >= 100) p else {
                            var dev = p.devProgress + 18 + club.academyLevel * 4
                            var o = p.overall
                            while (dev >= 100 && o < 100) { dev -= 100; o++ }
                            p.copy(overall = o, devProgress = dev.coerceIn(0, 99))
                        }
                    }
                )
            }

            val userIsHome = finished.homeClubId == state.userClubId
            val uFor = if (userIsHome) finished.homeGoals else finished.awayGoals
            val uAg = if (userIsHome) finished.awayGoals else finished.homeGoals
            val nextStats = state.managerStats.copy(
                matches = state.managerStats.matches + 1,
                wins = state.managerStats.wins + if (uFor > uAg) 1 else 0,
                draws = state.managerStats.draws + if (uFor == uAg) 1 else 0,
                losses = state.managerStats.losses + if (uFor < uAg) 1 else 0,
                goalsFor = state.managerStats.goalsFor + uFor,
                goalsAgainst = state.managerStats.goalsAgainst + uAg
            )

            val nextDay = state.currentMatchday + 1
            val newTrophies = state.trophies.toMutableList()
            if (nextDay > state.totalMatchdays) {
                val userIds = updatedClubs.filter { it.leagueId == state.userLeagueId }.map { it.id }.toSet()
                val champ = tableMap.values.filter { it.clubId in userIds }.sortedWith(
                    compareByDescending<LeagueEntry> { it.points }
                        .thenByDescending { it.goalDiff }
                        .thenByDescending { it.goalsFor }
                ).firstOrNull()
                if (champ != null && champ.clubId == state.userClubId) {
                    newTrophies.add(
                        TrophyRecord(
                            season = state.seasonLabel,
                            titleAr = "بطل ${WorldCatalog.leagueById(state.userLeagueId).nameAr}",
                            clubNameAr = state.userClub.nameAr,
                            points = champ.points
                        )
                    )
                }
            }

            val baseNextState = state.copy(
                currentMatchday = nextDay,
                dayNumber = state.dayNumber + 3,
                clubs = updatedClubs,
                fixtures = newFixtures,
                table = tableMap.values.toList(),
                trophies = newTrophies,
                managerStats = nextStats
            )
            CareerWorldEngine.processMatchdayEcosystem(
                state = baseNextState.copy(currentMatchday = state.currentMatchday),
                updatedClubs = updatedClubs,
                userGoalsFor = uFor,
                userGoalsAgainst = uAg
            ).copy(currentMatchday = nextDay)
        }
    }

    private fun advanceCupFixture(finished: LiveMatchState) {
        updateCareerAndPersist { state ->
            val target = state.cupFixtures.firstOrNull { it.id == finished.fixtureId } ?: return@updateCareerAndPersist state
            val userWon = if (finished.homeGoals != finished.awayGoals) {
                if (finished.homeClubId == state.userClubId) finished.homeGoals > finished.awayGoals else finished.awayGoals > finished.homeGoals
            } else {
                finished.penaltyNote?.contains(state.userClub.nameAr) == true
            }

            val updatedCurrentRound = state.cupFixtures.map { cf ->
                if (cf.id == target.id) {
                    cf.copy(played = true, homeGoals = finished.homeGoals, awayGoals = finished.awayGoals, penaltyNote = finished.penaltyNote)
                } else if (cf.competition == target.competition && cf.roundIndex == target.roundIndex && !cf.played) {
                    val h = state.clubById(cf.homeClubId)
                    val a = state.clubById(cf.awayClubId)
                    if (h != null && a != null) {
                        val sim = MatchEngine.quickSimulateFixture(
                            com.example.sm27.model.Fixture(cf.id, 0, cf.homeClubId, cf.awayClubId), h, a
                        )
                        val pen = if (sim.fixture.homeGoals == sim.fixture.awayGoals) {
                            val w = if (Random.nextBoolean()) h.nameAr else a.nameAr
                            "ترجيح ($w)"
                        } else null
                        cf.copy(played = true, homeGoals = sim.fixture.homeGoals, awayGoals = sim.fixture.awayGoals, penaltyNote = pen)
                    } else cf
                } else cf
            }.toMutableList()

            val newTrophies = state.trophies.toMutableList()
            val thisRoundMatches = updatedCurrentRound.filter { it.competition == target.competition && it.roundIndex == target.roundIndex }
            val nextRoundExists = updatedCurrentRound.any { it.competition == target.competition && it.roundIndex == target.roundIndex + 1 }

            if (target.roundIndex == 2 && userWon) {
                newTrophies.add(
                    TrophyRecord(
                        season = state.seasonLabel,
                        titleAr = target.competition.labelAr,
                        clubNameAr = state.userClub.nameAr,
                        points = 0
                    )
                )
            }
            val updatedClubsWithHonors = if (target.roundIndex == 2 && userWon) {
                state.clubs.map { c ->
                    if (c.id != state.userClubId) c else when (target.competition) {
                        CompetitionType.UCL -> c.copy(honors = c.honors.copy(uclTitles = c.honors.uclTitles + 1))
                        CompetitionType.UEL, CompetitionType.UECL -> c.copy(honors = c.honors.copy(uelTitles = c.honors.uelTitles + 1))
                        CompetitionType.DOMESTIC_CUP -> c.copy(honors = c.honors.copy(domesticCups = c.honors.domesticCups + 1))
                        else -> c
                    }
                }
            } else state.clubs

            if (target.roundIndex < 2 && thisRoundMatches.all { it.played } && !nextRoundExists) {
                val winners = thisRoundMatches.map { m ->
                    when {
                        m.homeGoals > m.awayGoals -> m.homeClubId
                        m.awayGoals > m.homeGoals -> m.awayClubId
                        m.penaltyNote?.contains(state.clubById(m.homeClubId)?.nameAr.orEmpty()) == true -> m.homeClubId
                        else -> m.awayClubId
                    }
                }
                val nextLabel = if (target.roundIndex == 0) "نصف النهائي" else "النهائي"
                for (i in 0 until winners.size step 2) {
                    if (i + 1 < winners.size) {
                        updatedCurrentRound.add(
                            CupFixture(
                                id = "${target.competition.name.lowercase()}_r${target.roundIndex + 1}_$i",
                                competition = target.competition,
                                roundLabelAr = nextLabel,
                                roundIndex = target.roundIndex + 1,
                                homeClubId = winners[i],
                                awayClubId = winners[i + 1]
                            )
                        )
                    }
                }
            }

            state.copy(clubs = updatedClubsWithHonors, cupFixtures = updatedCurrentRound, trophies = newTrophies)
        }
    }

    fun startNextSeason() {
        updateCareerHeavyAsync { state ->
            val startYear = state.seasonLabel.substringBefore('/').toIntOrNull() ?: 2026
            val nextLabel = "${startYear + 1}/${(startYear + 2) % 100}"
            // Precompute sorted league positions once (O(N) instead of O(N^2))
            val posByClubId = mutableMapOf<String, Int>()
            WorldCatalog.leagues.forEach { lg ->
                state.sortedTable(lg.id).forEachIndexed { idx, entry ->
                    posByClubId[entry.clubId] = idx
                }
            }
            val updatedClubs = state.clubs.map { club ->
                val pos = posByClubId[club.id] ?: 10
                val prizeBonus = when (pos) { 0 -> 45f; 1 -> 30f; 2 -> 20f; else -> 10f }
                club.copy(
                    budgetM = ((club.budgetM + prizeBonus) * 10f).roundToInt() / 10f,
                    squad = club.squad.map { p ->
                        val delta = when {
                            p.age <= 22 && p.overall < p.potential -> 2
                            p.age <= 26 && p.overall < p.potential -> 1
                            p.age >= 33 -> -1
                            else -> 0
                        }
                        p.copy(age = p.age + 1, overall = (p.overall + delta).coerceIn(58, 96), stamina = 98, seasonGoals = 0, seasonAssists = 0, seasonApps = 0)
                    },
                    academyU21 = club.academyU21.map { p -> p.copy(age = p.age + 1, overall = (p.overall + 2).coerceAtMost(p.potential)) },
                    academyU19 = club.academyU19.map { p -> p.copy(age = p.age + 1, overall = (p.overall + 2).coerceAtMost(p.potential)) }
                )
            }
            // Pre-index arrivals and loan returns once (O(N) instead of O(N^2)!)
            val arrivalsByClub = updatedClubs.flatMap { it.squad }
                .filter { it.preContractClubId != null }
                .groupBy { it.preContractClubId!! }
            val loanReturnsByClub = updatedClubs.flatMap { it.squad }
                .filter { it.isOnLoan && it.loanFromClubId != null }
                .groupBy { it.loanFromClubId!! }

            val clubsAfterTransfers = updatedClubs.map { club ->
                val staying = club.squad.filter { !it.isOnLoan && it.preContractClubId == null }.map { p ->
                    p.copy(contractYears = (p.contractYears - 1).coerceAtLeast(0))
                }.toMutableList()
                arrivalsByClub[club.id]?.forEach { p ->
                    staying.add(p.copy(clubId = club.id, preContractClubId = null, contractYears = 3, isOnLoan = false, loanFromClubId = null, morale = 90))
                }
                loanReturnsByClub[club.id]?.forEach { p ->
                    staying.add(p.copy(clubId = club.id, isOnLoan = false, loanFromClubId = null, contractYears = 2))
                }
                val finalSquad = staying.distinctBy { it.id }
                val finalStart = club.startingIds.filter { id -> finalSquad.any { it.id == id } }.toMutableList()
                while (finalStart.size < 11 && finalSquad.any { it.id !in finalStart }) {
                    finalStart.add(finalSquad.first { it.id !in finalStart }.id)
                }
                club.copy(squad = finalSquad, startingIds = finalStart)
            }
            val allFixtures = WorldCatalog.leagues.flatMap { lg ->
                val ids = clubsAfterTransfers.filter { it.leagueId == lg.id }.map { it.id }
                SeedData.generateDoubleRoundRobinFixtures(ids, lg.id)
            }
            state.copy(
                seasonLabel = nextLabel,
                currentMatchday = 1,
                daysUntilNextMatch = 3,
                totalMatchdays = allFixtures.maxOfOrNull { it.matchday } ?: 10,
                clubs = clubsAfterTransfers,
                fixtures = allFixtures,
                table = clubsAfterTransfers.map { LeagueEntry(clubId = it.id) },
                cupFixtures = SeedData.createAllCompetitions(clubsAfterTransfers, state.userClubId),
                newsFeed = (listOf(NewsItem("szn_${nextLabel}", state.dayNumber, 1, NewsCategory.BOARD, "بداية موسم $nextLabel!", "تمت عودة اللاعبين المعارين وإتمام انتقالات العقود المنتهية.")) + state.newsFeed).take(30)
            )
        }
    }

    private fun nextDayCheck(state: CareerState, tableMap: Map<String, LeagueEntry>, clubId: String): Boolean {
        if (state.currentMatchday + 1 <= state.totalMatchdays) return false
        val club = state.clubById(clubId) ?: return false
        val ids = state.clubs.filter { it.leagueId == club.leagueId }.map { it.id }.toSet()
        val champ = tableMap.values.filter { it.clubId in ids }.sortedWith(
            compareByDescending<LeagueEntry> { it.points }
                .thenByDescending { it.goalDiff }
                .thenByDescending { it.goalsFor }
        ).firstOrNull()
        return champ?.clubId == clubId
    }

    private fun applyResult(entry: LeagueEntry, scored: Int, conceded: Int): LeagueEntry {
        val code = when { scored > conceded -> "W"; scored == conceded -> "D"; else -> "L" }
        return entry.copy(
            played = entry.played + 1,
            won = entry.won + if (code == "W") 1 else 0,
            drawn = entry.drawn + if (code == "D") 1 else 0,
            lost = entry.lost + if (code == "L") 1 else 0,
            goalsFor = entry.goalsFor + scored,
            goalsAgainst = entry.goalsAgainst + conceded,
            form = (entry.form + code).takeLast(5)
        )
    }

    override fun onCleared() {
        super.onCleared()
        matchLoopJob?.cancel()
    }
}
