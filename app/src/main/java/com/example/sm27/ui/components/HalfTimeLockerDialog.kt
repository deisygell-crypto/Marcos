package com.example.sm27.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.sm27.engine.LiveMatchState
import com.example.sm27.model.Club
import com.example.sm27.model.FormationType
import com.example.sm27.model.Mentality
import com.example.sm27.model.PressingStyle
import com.example.sm27.model.TacticsConfig
import com.example.sm27.model.TeamTalkOption
import com.example.sm27.model.TempoStyle
import com.example.ui.theme.CardCrimson
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TacticalSky

/**
 * Interactive Half-Time Locker Room dialog allowing the manager to:
 * 1) Deliver a motivational / tactical Team Talk to the players
 * 2) Make substitutions before the 2nd half starts
 * 3) Adjust formation, mentality, pressing, tempo, and tactical toggles
 */
@Composable
fun HalfTimeLockerDialog(
    match: LiveMatchState,
    activeUserClub: Club,
    userIsHome: Boolean,
    onSelectTalk: (TeamTalkOption) -> Unit,
    onUpdateTactics: (TacticsConfig) -> Unit,
    onMakeSub: (outId: String, inId: String) -> Boolean,
    onStartSecondHalf: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Talk, 1=Subs, 2=Tactics
    var selectedOut by remember { mutableStateOf<String?>(null) }

    val tactics = if (userIsHome) match.homeTactics else match.awayTactics
    val lineupIds = if (userIsHome) match.homeLineupIds else match.awayLineupIds
    val subsUsed = if (userIsHome) match.homeSubsUsed else match.awaySubsUsed
    val onPitch = lineupIds.mapNotNull { id -> activeUserClub.squad.firstOrNull { it.id == id } }
    val bench = activeUserClub.squad.filter { it.id !in lineupIds }

    Dialog(
        onDismissRequest = { /* User must explicitly start 2nd half */ },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = StadiumNight,
            border = BorderStroke(1.5.dp, FloodlightGold)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header with score
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "استراحة بين الشوطين (45')",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = FloodlightGold
                        )
                        Text(
                            "غرفة الملابس — وجّه خطابك وعدّل الخطة والتبديلات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0E222B),
                        border = BorderStroke(1.dp, PitchEmerald)
                    ) {
                        Text(
                            "${match.homeGoals} - ${match.awayGoals}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PitchEmerald,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Tabs
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        icon = { Icon(Icons.Outlined.Campaign, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("الخطاب", maxLines = 1, fontSize = 11.sp) }
                    )
                    SegmentedButton(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        icon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("تبديلات ($subsUsed/5)", maxLines = 1, fontSize = 10.sp) }
                    )
                    SegmentedButton(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        icon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("التكتيك", maxLines = 1, fontSize = 11.sp) }
                    )
                }

                when (tab) {
                    0 -> Column(
                        modifier = Modifier
                            .height(310.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TeamTalkOption.entries.forEach { talk ->
                            val selected = match.selectedTeamTalk == talk
                            Surface(
                                onClick = { onSelectTalk(talk) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) PitchEmerald.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) PitchEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            talk.labelAr,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) PitchEmerald else Color.White
                                        )
                                        if (selected) {
                                            Text("مُختار ✓", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PitchEmerald)
                                        }
                                    }
                                    Text(talk.descAr, style = MaterialTheme.typography.labelSmall, color = FloodlightGold)
                                    Text(talk.quoteAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    1 -> Column(modifier = Modifier.height(310.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (selectedOut == null) "اضغط لاعباً للخروج من التشكيلة:" else "اختر البديل للدخول الآن:",
                            style = MaterialTheme.typography.labelSmall,
                            color = FloodlightGold
                        )
                        if (subsUsed >= 5) {
                            Text("استنفدت التبديلات الـ 5.", style = MaterialTheme.typography.bodySmall, color = CardCrimson)
                        }
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val list = if (selectedOut == null) onPitch else bench
                            items(list, key = { it.id }) { p ->
                                Surface(
                                    onClick = {
                                        if (subsUsed >= 5) return@Surface
                                        val outId = selectedOut
                                        if (outId == null) selectedOut = p.id
                                        else {
                                            onMakeSub(outId, p.id)
                                            selectedOut = null
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedOut == p.id) FloodlightGold.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        PlayerFaceAvatar(p.faceSeed, p.countryCode, activeUserClub.primaryColor, activeUserClub.secondaryColor, size = 34.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(p.position.code, fontFamily = JetBrainsMonoFamily, color = TacticalSky, modifier = Modifier.width(36.dp), fontSize = 11.sp)
                                        Text(p.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Text("OVR ${p.overall}", fontFamily = JetBrainsMonoFamily, color = PitchEmerald, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }

                    else -> Column(
                        modifier = Modifier
                            .height(310.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("التشكيلة", style = MaterialTheme.typography.labelLarge, color = PitchEmerald)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FormationType.entries.forEach { f ->
                                FilterChip(selected = tactics.formation == f, onClick = { onUpdateTactics(tactics.copy(formation = f)) }, label = { Text(f.labelAr, fontSize = 11.sp) })
                            }
                        }
                        Text("العقلية", style = MaterialTheme.typography.labelLarge, color = FloodlightGold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Mentality.entries.forEach { m ->
                                FilterChip(selected = tactics.mentality == m, onClick = { onUpdateTactics(tactics.copy(mentality = m)) }, label = { Text(m.labelAr, fontSize = 11.sp) })
                            }
                        }
                        Text("الضغط", style = MaterialTheme.typography.labelLarge, color = TacticalSky)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PressingStyle.entries.forEach { p ->
                                FilterChip(selected = tactics.pressing == p, onClick = { onUpdateTactics(tactics.copy(pressing = p)) }, label = { Text(p.labelAr, fontSize = 11.sp) })
                            }
                        }
                        Text("إيقاع اللعب", style = MaterialTheme.typography.labelLarge, color = PitchEmerald)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TempoStyle.entries.forEach { tm ->
                                FilterChip(selected = tactics.tempo == tm, onClick = { onUpdateTactics(tactics.copy(tempo = tm)) }, label = { Text(tm.labelAr, fontSize = 11.sp) })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = tactics.offsideTrap,
                                onClick = { onUpdateTactics(tactics.copy(offsideTrap = !tactics.offsideTrap)) },
                                label = { Text("مصيدة تسلل", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = tactics.counterAttack,
                                onClick = { onUpdateTactics(tactics.copy(counterAttack = !tactics.counterAttack)) },
                                label = { Text("هجمة مرتدة", fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Button(
                    onClick = onStartSecondHalf,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_second_half_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = StadiumNight)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "بدء الشوط الثاني",
                        color = StadiumNight,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
