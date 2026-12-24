package com.example.sm27.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.sm27.model.AttackApproach
import com.example.sm27.model.AttackFocus
import com.example.sm27.model.BuildUpStyle
import com.example.sm27.model.Club
import com.example.sm27.model.DefensiveLineHeight
import com.example.sm27.model.FormationType
import com.example.sm27.model.ManagerPreset
import com.example.sm27.model.Mentality
import com.example.sm27.model.PitchWidth
import com.example.sm27.model.Player
import com.example.sm27.model.PlayerInstruction
import com.example.sm27.model.PlayerRole
import com.example.sm27.model.PressingStyle
import com.example.sm27.model.RunArrow
import com.example.sm27.model.RunArrowKind
import com.example.sm27.model.SavedTactic
import com.example.sm27.model.SquadTier
import com.example.sm27.model.TacklingIntensity
import com.example.sm27.model.TacticsConfig
import com.example.sm27.model.TempoStyle
import com.example.sm27.model.TrainingFocus
import com.example.sm27.ui.components.KpiTile
import com.example.sm27.ui.components.OwnPlayerContractDialog
import com.example.sm27.ui.components.OvrBadge
import com.example.sm27.ui.components.PlayerDetailDialog
import com.example.sm27.ui.components.PlayerFaceAvatar
import com.example.ui.theme.CardCrimson
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchChalk
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TacticalSky
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class BoardMode(val labelAr: String) {
    SWAP("تبديل"),
    DRAG("تحريك حر"),
    DRAW("رسم سهم")
}

@Composable
fun TacticsScreen(
    club: Club,
    lastTrainingNote: String,
    onUpdateTactics: (TacticsConfig) -> Unit,
    onApplyPreset: (ManagerPreset) -> Unit,
    onRunTraining: (TrainingFocus) -> Unit,
    onSwapPlayers: (String, String) -> Unit,
    onMoveSlot: (slotIndex: Int, x: Float, y: Float) -> Unit,
    onAddArrow: (RunArrow) -> Unit,
    onUndoArrow: () -> Unit,
    onClearDrawings: () -> Unit,
    onAssignRole: (playerId: String, role: PlayerRole) -> Unit,
    onAssignInstruction: (playerId: String, instruction: PlayerInstruction) -> Unit = { _, _ -> },
    savedTactics: List<SavedTactic> = emptyList(),
    onSaveCustomTactic: (name: String, notes: String) -> String = { _, _ -> "" },
    onLoadCustomTactic: (SavedTactic) -> String = { "" },
    onDeleteCustomTactic: (String) -> Unit = {},
    onRenewContract: (playerId: String, wageK: Int, years: Int, clauseM: Float, bonusM: Float) -> Result<String>,
    onPromoteYouth: (playerId: String, tier: SquadTier) -> Result<String>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var sectionTab by remember { mutableIntStateOf(0) } // 0=Movement, 1=Attack, 2=Defense, 3=Style & Training
    var selectedPlayerId by remember { mutableStateOf<String?>(null) }
    var inspectedPlayer by remember { mutableStateOf<Player?>(null) }
    var boardMode by remember { mutableStateOf(BoardMode.SWAP) }
    var arrowKind by remember { mutableStateOf(RunArrowKind.ATTACK_RUN) }
    var squadTab by remember { mutableStateOf(SquadTier.FIRST_TEAM) }
    val tactics = club.tactics

    fun handlePlayerTap(player: Player) {
        val current = selectedPlayerId
        if (current == null) selectedPlayerId = player.id
        else if (current == player.id) { selectedPlayerId = null; inspectedPlayer = player }
        else { onSwapPlayers(current, player.id); selectedPlayerId = null }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.tactics_title), style = MaterialTheme.typography.titleLarge)
                    tactics.presetNameAr?.let {
                        Text("أسلوب المدرب: $it", style = MaterialTheme.typography.labelSmall, color = FloodlightGold)
                    }
                }
                Text("تناغم ${club.chemistry}%", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = PitchEmerald)
            }
        }

        // Line Ratings
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile(stringResource(R.string.tactics_attack), club.attackRating.toString(), FloodlightGold, Modifier.weight(1f))
                KpiTile(stringResource(R.string.tactics_midfield), club.midfieldRating.toString(), PitchEmerald, Modifier.weight(1f))
                KpiTile(stringResource(R.string.tactics_defense), club.defenseRating.toString(), TacticalSky, Modifier.weight(1f))
            }
        }

        // 4 Dedicated Tactical Sections
        item {
            val sections = listOf("التحركات", "الهجوم", "الدفاع", "النوع والتدريب")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                sections.forEachIndexed { i, title ->
                    SegmentedButton(
                        selected = sectionTab == i,
                        onClick = { sectionTab = i },
                        shape = SegmentedButtonDefaults.itemShape(i, sections.size),
                        label = { Text(title, maxLines = 1, fontSize = 10.sp) }
                    )
                }
            }
        }

        // Famous Manager Tactical Presets (Always quick-accessible!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("تكتيكات المدربين الكبار (تطبيق فوري)", style = MaterialTheme.typography.labelSmall, color = FloodlightGold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ManagerPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = tactics.presetNameAr == preset.coachNameAr,
                            onClick = { onApplyPreset(preset) },
                            label = { Text("${preset.coachNameAr} • ${preset.formation.label}", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FloodlightGold.copy(alpha = 0.25f),
                                selectedLabelColor = FloodlightGold
                            )
                        )
                    }
                }
            }
        }

        // Custom Tactic Builder & Saved Blueprints
        item {
            var customName by remember { mutableStateOf("") }
            var customIdea by remember(tactics.ideaNotesAr) { mutableStateOf(tactics.ideaNotesAr) }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("بناء وحفظ تكتيكك الخاص (رسم + مراكز + أفكار)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PitchEmerald)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("اسم التكتيك الخاص", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val msg = onSaveCustomTactic(customName, customIdea)
                                if (msg.isNotBlank()) onShowMessage(msg)
                                customName = ""
                            },
                            modifier = Modifier.height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                        ) {
                            Text("حفظ", color = StadiumNight, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedTextField(
                        value = customIdea,
                        onValueChange = {
                            customIdea = it
                            onUpdateTactics(tactics.copy(ideaNotesAr = it))
                        },
                        label = { Text("فكرة وأسلوب التكتيك (اختياري)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (savedTactics.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            savedTactics.forEach { st ->
                                Surface(
                                    onClick = { onShowMessage(onLoadCustomTactic(st)) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = TacticalSky.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, TacticalSky.copy(alpha = 0.6f))
                                ) {
                                    Row(modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${st.nameAr} (${st.tactics.formation.label})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TacticalSky)
                                        IconButton(onClick = { onDeleteCustomTactic(st.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف التكتيك", tint = CardCrimson, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        when (sectionTab) {
            // ---------------- 1. MOVEMENT & PITCH BOARD ----------------
            0 -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FormationType.entries.forEach { formation ->
                            FilterChip(
                                selected = tactics.formation == formation,
                                onClick = { onUpdateTactics(tactics.copy(formation = formation, presetNameAr = null)) },
                                label = { Text(formation.labelAr) },
                                modifier = Modifier.testTag("formation_${formation.id}")
                            )
                        }
                    }
                }
                item {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BoardMode.entries.forEach { mode ->
                                    val active = boardMode == mode
                                    val icon = when (mode) { BoardMode.SWAP -> Icons.Outlined.SwapHoriz; BoardMode.DRAG -> Icons.Outlined.OpenWith; BoardMode.DRAW -> Icons.Outlined.Edit }
                                    Surface(onClick = { boardMode = mode; selectedPlayerId = null }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), color = if (active) PitchEmerald else MaterialTheme.colorScheme.surfaceVariant) {
                                        Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                            Icon(icon, contentDescription = null, tint = if (active) StadiumNight else PitchEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(mode.labelAr, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (active) StadiumNight else MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                if (boardMode == BoardMode.DRAW) {
                                    Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        RunArrowKind.entries.forEach { kind ->
                                            FilterChip(selected = arrowKind == kind, onClick = { arrowKind = kind }, label = { Text(kind.labelAr, fontSize = 11.sp) })
                                        }
                                    }
                                } else {
                                    Text(if (boardMode == BoardMode.SWAP) "اضغط لاعبين للتبديل أو مرتين للبطاقة" else "اسحب أي لاعب بحرية لتموضعه الخاص", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                }
                                IconButton(onClick = onUndoArrow) { Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "تراجع", tint = FloodlightGold) }
                                IconButton(onClick = onClearDrawings) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "مسح", tint = CardCrimson) }
                            }
                        }
                    }
                }
                item {
                    InteractiveTacticalBoard(club, boardMode, arrowKind, selectedPlayerId, ::handlePlayerTap, onMoveSlot, onAddArrow)
                }
            }

            // ---------------- 2. ATTACK SECTION ----------------
            1 -> {
                item {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, FloodlightGold.copy(alpha = 0.5f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("قسم الهجوم وصناعة الفرص", style = MaterialTheme.typography.titleMedium, color = FloodlightGold)
                            TacticChipRow("أسلوب اللعب والعقلية", Mentality.entries, tactics.mentality, { it.labelAr }) { onUpdateTactics(tactics.copy(mentality = it, presetNameAr = null)) }
                            TacticChipRow("طريقة الإنهاء والهجوم", AttackApproach.entries, tactics.attackApproach, { it.labelAr }) { onUpdateTactics(tactics.copy(attackApproach = it, presetNameAr = null)) }
                            TacticChipRow("تركيز الهجوم", AttackFocus.entries, tactics.attackFocus, { it.labelAr }) { onUpdateTactics(tactics.copy(attackFocus = it, presetNameAr = null)) }
                            TacticChipRow("إيقاع اللعب", TempoStyle.entries, tactics.tempo, { it.labelAr }) { onUpdateTactics(tactics.copy(tempo = it, presetNameAr = null)) }
                        }
                    }
                }
            }

            // ---------------- 3. DEFENSE SECTION ----------------
            2 -> {
                item {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, TacticalSky.copy(alpha = 0.5f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("قسم الدفاع والضغط", style = MaterialTheme.typography.titleMedium, color = TacticalSky)
                            TacticChipRow("شدة الضغط", PressingStyle.entries, tactics.pressing, { it.labelAr }) { onUpdateTactics(tactics.copy(pressing = it, presetNameAr = null)) }
                            TacticChipRow("ارتفاع خط الدفاع", DefensiveLineHeight.entries, tactics.lineHeight, { it.labelAr }) { onUpdateTactics(tactics.copy(lineHeight = it, presetNameAr = null)) }
                            TacticChipRow("حدة التدخلات والالتحامات", TacklingIntensity.entries, tactics.tackling, { it.labelAr }) { onUpdateTactics(tactics.copy(tackling = it, presetNameAr = null)) }
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = tactics.offsideTrap,
                                    onClick = { onUpdateTactics(tactics.copy(offsideTrap = !tactics.offsideTrap, presetNameAr = null)) },
                                    label = { Text("مصيدة التسلل") }
                                )
                                FilterChip(
                                    selected = tactics.counterAttack,
                                    onClick = { onUpdateTactics(tactics.copy(counterAttack = !tactics.counterAttack, presetNameAr = null)) },
                                    label = { Text("الهجمات المرتدة السريعة") }
                                )
                                FilterChip(
                                    selected = tactics.playOutFromBack,
                                    onClick = { onUpdateTactics(tactics.copy(playOutFromBack = !tactics.playOutFromBack, presetNameAr = null)) },
                                    label = { Text("البناء من الحارس") }
                                )
                            }
                        }
                    }
                }
            }

            // ---------------- 4. STYLE, BUILD-UP & DAILY TRAINING ----------------
            else -> {
                item {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("نوع اللعب وبناء الهجمة", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
                            TacticChipRow("بناء اللعب من الخلف", BuildUpStyle.entries, tactics.buildUp, { it.labelAr }) { onUpdateTactics(tactics.copy(buildUp = it, presetNameAr = null)) }
                            TacticChipRow("عرض الملعب والانتشار", PitchWidth.entries, tactics.width, { it.labelAr }) { onUpdateTactics(tactics.copy(width = it, presetNameAr = null)) }
                        }
                    }
                }
                item {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, FloodlightGold.copy(alpha = 0.45f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.FitnessCenter, contentDescription = null, tint = PitchEmerald)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("التدريبات اليومية والاستشفاء (تطوير حتى 100 قبل عمر 33)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PitchEmerald)
                            }
                            Text(lastTrainingNote, style = MaterialTheme.typography.labelSmall, color = FloodlightGold)
                            TrainingFocus.entries.forEach { focus ->
                                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(focus.titleAr, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                            Text(focus.descAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Button(
                                            onClick = { onRunTraining(focus) },
                                            colors = ButtonDefaults.buttonColors(containerColor = if (focus == TrainingFocus.REST_RECOVERY) PitchEmerald else TacticalSky)
                                        ) {
                                            Text("تنفيذ", color = StadiumNight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Squad Tier Selector (Bench / U21 / U19) with Readiness, Injury & Dev Progress!
        item {
            val tiers = SquadTier.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tiers.forEachIndexed { idx, tier ->
                    val count = when (tier) { SquadTier.FIRST_TEAM -> club.bench.size; SquadTier.U21 -> club.academyU21.size; SquadTier.U19 -> club.academyU19.size }
                    SegmentedButton(
                        selected = squadTab == tier,
                        onClick = { squadTab = tier },
                        shape = SegmentedButtonDefaults.itemShape(idx, tiers.size),
                        label = { Text("${tier.labelAr} ($count)", maxLines = 1, fontSize = 11.sp) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            val displayList = when (squadTab) { SquadTier.FIRST_TEAM -> club.bench; SquadTier.U21 -> club.academyU21; SquadTier.U19 -> club.academyU19 }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                displayList.forEach { player ->
                    val isSelected = selectedPlayerId == player.id
                    Surface(
                        onClick = { if (squadTab == SquadTier.FIRST_TEAM) handlePlayerTap(player) else inspectedPlayer = player },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) FloodlightGold.copy(alpha = 0.2f) else if (player.isInjured) CardCrimson.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) FloodlightGold else if (player.isInjured) CardCrimson else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PlayerFaceAvatar(player.faceSeed, player.countryCode, club.primaryColor, club.secondaryColor, size = 38.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(player.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val status = when {
                                        player.isInjured -> "مصاب (${player.injuredDays} يوم)"
                                        player.age < 33 -> "يتطور ${player.devProgress}%"
                                        else -> "ثابت (33+)"
                                    }
                                    Text("${player.position.code} • ${player.age}س • $status", style = MaterialTheme.typography.labelSmall, color = if (player.isInjured) CardCrimson else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (squadTab != SquadTier.FIRST_TEAM) {
                                    TextButton(onClick = { onPromoteYouth(player.id, squadTab).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } }, colors = ButtonDefaults.textButtonColors(contentColor = PitchEmerald)) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("تصعيد", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Text("${player.stamina}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = if (player.stamina >= 75) PitchEmerald else FloodlightGold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                OvrBadge(ovr = player.overall)
                            }
                            if (player.age < 33 && player.overall < 100 && !player.isInjured) {
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { player.devProgress / 100f },
                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                                    color = PitchEmerald,
                                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedPlayer?.let { p ->
        val isYouth = p.squadTier != SquadTier.FIRST_TEAM
        if (isYouth) {
            PlayerDetailDialog(
                player = p,
                clubName = club.nameAr,
                kitPrimary = club.primaryColor,
                kitSecondary = club.secondaryColor,
                primaryActionLabel = "تصعيد للفريق الأول",
                onPrimaryAction = { onPromoteYouth(p.id, p.squadTier).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                onDismiss = { inspectedPlayer = null }
            )
        } else {
            val livePlayer = club.squad.firstOrNull { it.id == p.id } ?: p
            OwnPlayerContractDialog(
                player = livePlayer,
                club = club,
                onRenew = { w, y, c, b -> onRenewContract(livePlayer.id, w, y, c, b).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                onAssignRole = { role -> onAssignRole(livePlayer.id, role); onShowMessage("تم تعيين دور ${role.labelAr} لـ ${livePlayer.name}") },
                onAssignInstruction = { ins -> onAssignInstruction(livePlayer.id, ins); onShowMessage("تم تعيين تعليمات «${ins.labelAr}» لـ ${livePlayer.name}") },
                onDismiss = { inspectedPlayer = null }
            )
        }
    }
}

@Composable
private fun <T> TacticChipRow(label: String, items: List<T>, selected: T, labelOf: (T) -> String, onSelect: (T) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { item ->
                FilterChip(
                    selected = item == selected,
                    onClick = { onSelect(item) },
                    label = { Text(labelOf(item)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = PitchEmerald)
                )
            }
        }
    }
}

@Composable
private fun InteractiveTacticalBoard(
    club: Club,
    boardMode: BoardMode,
    arrowKind: RunArrowKind,
    selectedPlayerId: String?,
    onPlayerTap: (Player) -> Unit,
    onMoveSlot: (slotIndex: Int, x: Float, y: Float) -> Unit,
    onAddArrow: (RunArrow) -> Unit
) {
    val starters = club.starters
    val density = LocalDensity.current
    var draftStart by remember { mutableStateOf<Offset?>(null) }
    var draftEnd by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().height(440.dp).clip(RoundedCornerShape(20.dp))
            .border(1.5.dp, if (boardMode == BoardMode.DRAW) FloodlightGold else PitchEmerald.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
    ) {
        val pitchWPx = with(density) { maxWidth.toPx() }
        val pitchHPx = with(density) { maxHeight.toPx() }

        Image(painter = painterResource(id = R.drawable.img_sm27_tactics_bg), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)

        Canvas(
            modifier = Modifier.fillMaxSize().then(
                if (boardMode == BoardMode.DRAW) {
                    Modifier.pointerInput(arrowKind, pitchWPx, pitchHPx) {
                        detectDragGestures(
                            onDragStart = { start -> draftStart = start; draftEnd = start },
                            onDrag = { change, _ -> change.consume(); draftEnd = change.position },
                            onDragEnd = {
                                val s = draftStart; val e = draftEnd
                                if (s != null && e != null) {
                                    val dx = (e.x - s.x) / pitchWPx; val dy = (e.y - s.y) / pitchHPx
                                    if (kotlin.math.hypot(dx, dy) > 0.06f) {
                                        onAddArrow(RunArrow("arr_${System.nanoTime()}", (s.x / pitchWPx).coerceIn(0.05f, 0.95f), (s.y / pitchHPx).coerceIn(0.05f, 0.95f), (e.x / pitchWPx).coerceIn(0.05f, 0.95f), (e.y / pitchHPx).coerceIn(0.05f, 0.95f), arrowKind))
                                    }
                                }
                                draftStart = null; draftEnd = null
                            },
                            onDragCancel = { draftStart = null; draftEnd = null }
                        )
                    }
                } else Modifier
            )
        ) {
            val w = size.width; val h = size.height; val pad = 14.dp.toPx(); val stroke = 1.6.dp.toPx(); val lineCol = PitchChalk.copy(alpha = 0.52f)
            drawRect(lineCol, Offset(pad, pad), Size(w - pad * 2, h - pad * 2), style = Stroke(stroke))
            drawLine(lineCol, Offset(pad, h / 2f), Offset(w - pad, h / 2f), strokeWidth = stroke)
            drawCircle(lineCol, w * 0.14f, Offset(w / 2f, h / 2f), style = Stroke(stroke))
            drawCircle(lineCol, 3.dp.toPx(), Offset(w / 2f, h / 2f))
            val boxW = w * 0.52f; val boxH = h * 0.15f
            drawRect(lineCol, Offset((w - boxW) / 2f, pad), Size(boxW, boxH), style = Stroke(stroke))
            drawRect(lineCol, Offset((w - boxW) / 2f, h - pad - boxH), Size(boxW, boxH), style = Stroke(stroke))
            club.tactics.runArrows.forEach { a -> drawTacticalArrow(Offset(a.fromX * w, a.fromY * h), Offset(a.toX * w, a.toY * h), Color(a.kind.colorHex), 3.2.dp.toPx()) }
            val ds = draftStart; val de = draftEnd
            if (ds != null && de != null) drawTacticalArrow(ds, de, Color(arrowKind.colorHex).copy(alpha = 0.9f), 3.6.dp.toPx())
        }

        val tokenW = 64.dp
        val tokenWPx = with(density) { tokenW.toPx() }
        val tokenHPx = with(density) { 58.dp.toPx() }
        starters.forEachIndexed { idx, player ->
            val slot = club.tactics.slotFor(idx)
            val isSelected = player.id == selectedPlayerId
            val xPx = (pitchWPx * slot.x) - tokenWPx / 2f
            val yPx = (pitchHPx * slot.y) - tokenHPx / 2f
            var dragOffset by remember(idx, slot.x, slot.y) { mutableStateOf(Offset.Zero) }

            Column(
                modifier = Modifier
                    .offset { IntOffset((xPx + dragOffset.x).roundToInt(), (yPx + dragOffset.y).roundToInt()) }
                    .width(tokenW)
                    .then(
                        when (boardMode) {
                            BoardMode.SWAP -> Modifier.clickable { onPlayerTap(player) }
                            BoardMode.DRAG -> Modifier.pointerInput(idx, slot.x, slot.y, pitchWPx, pitchHPx) {
                                detectDragGestures(
                                    onDrag = { change, amount -> change.consume(); dragOffset += amount },
                                    onDragEnd = {
                                        val newX = (xPx + dragOffset.x + tokenWPx / 2f) / pitchWPx
                                        val newY = (yPx + dragOffset.y + tokenHPx / 2f) / pitchHPx
                                        dragOffset = Offset.Zero
                                        onMoveSlot(idx, newX, newY)
                                    },
                                    onDragCancel = { dragOffset = Offset.Zero }
                                )
                            }
                            BoardMode.DRAW -> Modifier
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PlayerFaceAvatar(
                    player.faceSeed, player.countryCode, club.primaryColor, club.secondaryColor, size = 40.dp,
                    borderColor = when {
                        player.isInjured -> CardCrimson
                        isSelected -> FloodlightGold
                        boardMode == BoardMode.DRAG -> TacticalSky
                        else -> Color.White
                    }
                )
                Spacer(modifier = Modifier.height(1.dp))
                Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (isSelected) FloodlightGold else Color(0xDC071015)).padding(horizontal = 4.dp, vertical = 1.dp)) {
                    Text(
                        "${player.name.substringAfterLast(' ').take(7)} ${player.overall}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                        color = if (isSelected) StadiumNight else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (player.tacticalRole != PlayerRole.DEFAULT) {
                    Text(
                        player.tacticalRole.code,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                        color = PitchEmerald,
                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xDD04100C)).padding(horizontal = 3.dp)
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTacticalArrow(start: Offset, end: Offset, color: Color, strokePx: Float) {
    drawLine(color.copy(alpha = 0.85f), start, end, strokeWidth = strokePx, cap = StrokeCap.Round)
    drawCircle(color, strokePx * 1.15f, start)
    val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
    val headLen = strokePx * 3.8f
    val p1 = Offset(end.x - (headLen * cos(angle - 0.52)).toFloat(), end.y - (headLen * sin(angle - 0.52)).toFloat())
    val p2 = Offset(end.x - (headLen * cos(angle + 0.52)).toFloat(), end.y - (headLen * sin(angle + 0.52)).toFloat())
    drawPath(Path().apply { moveTo(end.x, end.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); close() }, color)
}
