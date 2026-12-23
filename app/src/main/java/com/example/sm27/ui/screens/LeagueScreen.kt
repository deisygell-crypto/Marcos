package com.example.sm27.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.sm27.data.WorldCatalog
import com.example.sm27.model.CareerState
import com.example.sm27.model.CompetitionType
import com.example.sm27.model.CupFixture
import com.example.sm27.model.NationalTeam
import com.example.sm27.ui.components.ClubCrestBadge
import com.example.sm27.ui.components.ClubCrestBadgeRaw
import com.example.sm27.ui.components.FormDots
import com.example.sm27.ui.components.PlayerFaceAvatar
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TacticalSky

@Composable
fun LeagueScreen(
    career: CareerState,
    onPlayCupMatch: (CupFixture) -> Unit,
    onPlayInternational: (home: NationalTeam, away: NationalTeam) -> Unit,
    modifier: Modifier = Modifier
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0=Leagues, 1=Cups/UEFA, 2=NationalTeams, 3=Scorers
    var selectedLeagueId by remember(career.userLeagueId) { mutableStateOf(career.userLeagueId) }
    var selectedComp by remember { mutableStateOf(CompetitionType.UCL) }
    var selectedHomeNat by remember(career.nationalTeams) { mutableStateOf(career.nationalTeams.firstOrNull()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("البطولات والعالم", style = MaterialTheme.typography.titleLarge)
            Text(career.seasonLabel, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily), color = FloodlightGold)
        }

        val tabs = listOf("الدوريات", "أوروبا والكأس", "المنتخبات", "الهدافون")
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    label = { Text(label, maxLines = 1, fontSize = 11.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (tabIndex) {
            // ---------------- 16 LEAGUES (Big 5 T1+T2, Iraq, Egypt, Saudi, Turkey, PT, NL) ----------------
            0 -> {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorldCatalog.leagues.forEach { lg ->
                        FilterChip(
                            selected = selectedLeagueId == lg.id,
                            onClick = { selectedLeagueId = lg.id },
                            label = { Text(lg.nameAr, fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val sorted = career.sortedTable(selectedLeagueId)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("#", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(22.dp))
                    Text("النادي", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    Text("لعب", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.width(28.dp))
                    Text("فارق", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
                    Text("نقاط", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.width(36.dp))
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(sorted, key = { _, e -> e.clubId }) { idx, entry ->
                        val club = career.clubById(entry.clubId) ?: return@itemsIndexed
                        val isMe = club.id == career.userClubId
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isMe) PitchEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (isMe) PitchEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                    color = when (idx) { 0 -> FloodlightGold; 1, 2 -> PitchEmerald; else -> MaterialTheme.colorScheme.onSurfaceVariant },
                                    modifier = Modifier.width(24.dp)
                                )
                                ClubCrestBadge(club = club, size = 28.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        club.nameAr,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isMe) FontWeight.Bold else FontWeight.Medium),
                                        color = if (isMe) PitchEmerald else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (entry.form.isNotEmpty()) { Spacer(modifier = Modifier.height(2.dp)); FormDots(form = entry.form) }
                                }
                                Text("${entry.played}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), textAlign = TextAlign.Center, modifier = Modifier.width(28.dp))
                                val gd = if (entry.goalDiff > 0) "+${entry.goalDiff}" else "${entry.goalDiff}"
                                Text(gd, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily), textAlign = TextAlign.Center, color = if (entry.goalDiff >= 0) TacticalSky else MaterialTheme.colorScheme.error, modifier = Modifier.width(34.dp))
                                Text("${entry.points}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, modifier = Modifier.width(36.dp))
                            }
                        }
                    }
                }
            }

            // ---------------- EUROPEAN CUPS (UCL / UEL / UECL) & DOMESTIC CUP ----------------
            1 -> {
                val comps = listOf(CompetitionType.UCL, CompetitionType.UEL, CompetitionType.UECL, CompetitionType.DOMESTIC_CUP)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    comps.forEach { c ->
                        FilterChip(selected = selectedComp == c, onClick = { selectedComp = c }, label = { Text(c.labelAr, fontSize = 11.sp) })
                    }
                }
                val matches = career.cupFixtures.filter { it.competition == selectedComp }.sortedByDescending { it.roundIndex }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().height(118.dp).clip(RoundedCornerShape(16.dp))) {
                            Image(
                                painter = painterResource(id = R.drawable.img_sm27_ucl_night),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x22071015), Color(0xCC071015)))))
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                                Text(selectedComp.labelAr, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color(selectedComp.accentHex))
                                Text("أدوار خروج المغلوب • ربع النهائي ← نصف النهائي ← النهائي", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                    items(matches, key = { it.id }) { cf ->
                        val home = career.clubById(cf.homeClubId) ?: return@items
                        val away = career.clubById(cf.awayClubId) ?: return@items
                        val isUserMatch = home.id == career.userClubId || away.id == career.userClubId
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (isUserMatch) FloodlightGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(cf.roundLabelAr, style = MaterialTheme.typography.labelSmall, color = Color(selectedComp.accentHex))
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        ClubCrestBadge(home, 28.dp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(home.nameAr, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                    }
                                    Text(
                                        text = if (cf.played) "${cf.homeGoals} - ${cf.awayGoals}" else "VS",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                        color = if (cf.played) FloodlightGold else PitchEmerald
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                                        Text(away.nameAr, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        ClubCrestBadge(away, 28.dp)
                                    }
                                }
                                cf.penaltyNote?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = FloodlightGold, modifier = Modifier.padding(top = 4.dp))
                                }
                                if (!cf.played && isUserMatch) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { onPlayCupMatch(cf) },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                                    ) {
                                        Text("خوض المباراة الآن!", color = StadiumNight, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---------------- 16 NATIONAL TEAMS ----------------
            2 -> {
                val activeHome = selectedHomeNat ?: career.nationalTeams.firstOrNull()
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "اختر منتخبك ثم اضغط على أي خصم لخوض مباراة دولية مباشرة!",
                            style = MaterialTheme.typography.bodySmall,
                            color = FloodlightGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            career.nationalTeams.forEach { nt ->
                                FilterChip(
                                    selected = activeHome?.id == nt.id,
                                    onClick = { selectedHomeNat = nt },
                                    label = { Text(nt.nameAr, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                    items(career.nationalTeams.filter { it.id != activeHome?.id }, key = { it.id }) { opponent ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                ClubCrestBadgeRaw(opponent.shortCode, Color(opponent.primaryColorHex), Color(opponent.secondaryColorHex), 40.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(opponent.nameAr, style = MaterialTheme.typography.titleSmall)
                                    Text("${opponent.regionLabelAr} • قوة ${opponent.rating}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = { if (activeHome != null) onPlayInternational(activeHome, opponent) },
                                    colors = ButtonDefaults.buttonColors(containerColor = FloodlightGold)
                                ) {
                                    Text("مباراة ودية", color = StadiumNight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // ---------------- GLOBAL TOP SCORERS WITH FACE PORTRAITS ----------------
            else -> {
                val topScorers = remember(career.clubs) {
                    career.clubs.flatMap { c -> c.squad.map { it to c } }
                        .sortedWith(compareByDescending<Pair<com.example.sm27.model.Player, com.example.sm27.model.Club>> { it.first.seasonGoals }.thenByDescending { it.first.overall })
                        .take(25)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(topScorers, key = { _, pair -> pair.first.id }) { idx, (p, club) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = if (idx == 0) FloodlightGold else TacticalSky, modifier = Modifier.width(24.dp))
                                PlayerFaceAvatar(p.faceSeed, p.countryCode, club.primaryColor, club.secondaryColor, size = 38.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.bodyMedium)
                                    Text("${club.nameAr} • ${p.nationality}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${p.seasonGoals} هدف", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = PitchEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}
