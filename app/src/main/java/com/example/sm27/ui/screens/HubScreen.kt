package com.example.sm27.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.sm27.model.CareerState
import com.example.sm27.ui.components.ClubCrestBadge
import com.example.sm27.ui.components.FormDots
import com.example.sm27.ui.components.KpiTile
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TacticalSky

@Composable
fun HubScreen(
    career: CareerState,
    onPlayNextMatch: () -> Unit,
    onQuickSkipNextMatch: () -> Unit,
    onRunTraining: (com.example.sm27.model.TrainingFocus) -> Unit,
    onStartNextSeason: () -> Unit,
    onNavigateTactics: () -> Unit,
    onNavigateMarket: () -> Unit,
    onNavigateLeague: () -> Unit,
    onNavigateCareer: () -> Unit,
    onQuickSave: () -> Unit,
    onRespondUnion: (accept: Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val club = career.userClub
    val userEntry = career.table.firstOrNull { it.clubId == club.id }
    val nextFix = career.nextUserFixture
    val homeClub = nextFix?.let { career.clubById(it.homeClubId) }
    val awayClub = nextFix?.let { career.clubById(it.awayClubId) }
    val sortedTable = career.sortedTable()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Club Stadium Banner Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_sm27_stadium_hero),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x44071015), Color(0xEE071015))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClubCrestBadge(club = club, size = 60.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = club.nameAr,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "المدرب: ${career.managerName} • موسم ${career.seasonLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1DFE5)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PitchEmerald.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "المركز #${career.userPosition()} • ${club.leagueName}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = PitchEmerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            if (!userEntry?.form.isNullOrEmpty()) {
                                FormDots(form = userEntry?.form.orEmpty())
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${career.transferWindow.labelAr} • U21: ${club.academyU21.size} | U19: ${club.academyU19.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (career.transferWindow.isOpen) FloodlightGold else Color(0xFFB8CAD1)
                        )
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiTile(
                    label = stringResource(R.string.hub_budget),
                    value = "€${club.budgetM.toInt()}M",
                    accent = FloodlightGold,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = stringResource(R.string.hub_chemistry),
                    value = "${club.chemistry}%",
                    accent = PitchEmerald,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    label = "ثقة الإدارة",
                    value = "${career.boardConfidence}%",
                    accent = if (career.boardConfidence >= 55) TacticalSky else Color(0xFFEF4444),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Sacked Alert Banner (if manager loses board confidence)
        if (career.isSacked) {
            item {
                Surface(
                    onClick = onNavigateCareer,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF331114),
                    border = BorderStroke(1.5.dp, Color(0xFFEF4444))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("تمت إقالتك من تدريب ${club.nameAr}!", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color(0xFFFFB4B4))
                        Text("اضغط هنا لاستعراض عروض الأندية الجديدة والعودة للملاعب فوراً (${career.jobOffers.size} عروض).", style = MaterialTheme.typography.labelSmall, color = FloodlightGold)
                    }
                }
            }
        }

        // Live Alerts Strip: Quick Save + Incoming Offers + Job Offers
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onQuickSave,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = PitchEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.6f))
                ) {
                    Text(
                        "حفظ سريع",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PitchEmerald,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
                Surface(
                    onClick = onNavigateMarket,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (career.incomingOffers.isNotEmpty()) FloodlightGold else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "عروض لاعبين (${career.incomingOffers.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (career.incomingOffers.isNotEmpty()) FloodlightGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
                Surface(
                    onClick = onNavigateCareer,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (career.jobOffers.isNotEmpty()) TacticalSky else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "عروض تدريب (${career.jobOffers.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (career.jobOffers.isNotEmpty()) TacticalSky else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
            }
        }

        // Next Match / Season Finish Card
        item {
            if (career.isSeasonFinished) {
                val champ = sortedTable.firstOrNull()?.let { career.clubById(it.clubId) }
                val userWon = champ?.id == club.id
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.5.dp, FloodlightGold)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEvents,
                            contentDescription = null,
                            tint = FloodlightGold,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (userWon) "مبروك! أنت بطل الدوري!" else stringResource(R.string.hub_season_end),
                            style = MaterialTheme.typography.titleLarge,
                            color = FloodlightGold
                        )
                        Text(
                            text = "البطل: ${champ?.nameAr.orEmpty()} • مركزك النهائي: #${career.userPosition()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onStartNextSeason,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("hub_new_season_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FloodlightGold,
                                contentColor = StadiumNight
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.hub_new_season),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            } else if (nextFix != null && homeClub != null && awayClub != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.hub_next_match),
                                style = MaterialTheme.typography.labelLarge,
                                color = PitchEmerald
                            )
                            Text(
                                text = "الجولة ${career.currentMatchday} / ${career.totalMatchdays}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                ClubCrestBadge(club = homeClub, size = 54.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(homeClub.nameAr, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "OVR ${homeClub.averageOvr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "VS",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = FloodlightGold
                                )
                                Text(
                                    text = homeClub.stadiumName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                ClubCrestBadge(club = awayClub, size = 54.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(awayClub.nameAr, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "OVR ${awayClub.averageOvr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onPlayNextMatch,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(52.dp)
                                    .testTag("hub_play_match_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PitchEmerald,
                                    contentColor = StadiumNight
                                )
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.hub_play_match),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                            Surface(
                                onClick = onQuickSkipNextMatch,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("hub_skip_match_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF1A2932),
                                border = BorderStroke(1.dp, FloodlightGold.copy(alpha = 0.7f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "تخطي النتيجة",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = FloodlightGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pre-Match Squad Readiness, Preparation Countdown & Daily Training Card
        item {
            val readyCount = club.squad.count { it.isReadyForMatch }
            val tiredCount = club.squad.count { !it.isInjured && it.stamina < 68 }
            val injuredCount = club.squad.count { it.isInjured }
            val daysLeft = career.daysUntilNextMatch
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("فترة التحضير والتدريب قبل المباراة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PitchEmerald)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (daysLeft == 0) PitchEmerald.copy(alpha = 0.2f) else FloodlightGold.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (daysLeft == 0) "يوم المباراة!" else "متبقي $daysLeft يوم",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                color = if (daysLeft == 0) PitchEmerald else FloodlightGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("جاهز", readyCount.toString(), PitchEmerald, Modifier.weight(1f))
                        KpiTile("مرهق", tiredCount.toString(), FloodlightGold, Modifier.weight(1f))
                        KpiTile("مصاب", injuredCount.toString(), Color(0xFFEF4444), Modifier.weight(1f))
                    }
                    Text(career.lastTrainingNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRunTraining(com.example.sm27.model.TrainingFocus.TACTICAL) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalSky)
                        ) {
                            Text("تدريب وتقدم يوم", color = StadiumNight, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Button(
                            onClick = { onRunTraining(com.example.sm27.model.TrainingFocus.REST_RECOVERY) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                        ) {
                            Text("راحة واستشفاء", color = StadiumNight, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Club Presidency (Simulated Board) & Strong Players' Union Dynamics
        item {
            val pres = career.effectivePresident
            val union = career.effectiveUnion
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (union.activeDemand != null) FloodlightGold else TacticalSky.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الرئاسة المحاكاة • ${pres.nameAr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TacticalSky)
                        Text(pres.personality.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FloodlightGold)
                    }
                    Text(pres.directiveAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("صبر الرئيس", "${pres.patiencePct}%", if (pres.patiencePct >= 50) TacticalSky else Color(0xFFEF4444), Modifier.weight(1f))
                        KpiTile("قوة النقابة", "${union.powerPct}%", FloodlightGold, Modifier.weight(1f))
                        KpiTile("رضا اللاعبين", "${union.satisfactionPct}%", if (union.satisfactionPct >= 55) PitchEmerald else Color(0xFFEF4444), Modifier.weight(1f))
                    }
                    val demand = union.activeDemand
                    if (demand != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF2B1C07),
                            border = BorderStroke(1.dp, FloodlightGold)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("مطالبة عاجلة من نقابة اللاعبين: ${demand.titleAr}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = FloodlightGold)
                                Text(demand.bodyAr, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onRespondUnion(true) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                                    ) {
                                        Text(demand.acceptLabelAr, color = StadiumNight, fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Surface(
                                        onClick = { onRespondUnion(false) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(24.dp),
                                        color = Color(0xFF331114),
                                        border = BorderStroke(1.dp, Color(0xFFEF4444))
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                            Text(demand.rejectLabelAr, color = Color(0xFFFFB4B4), fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(union.lastOutcomeAr, style = MaterialTheme.typography.labelSmall, color = PitchEmerald)
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onNavigateTactics,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.GridView, contentDescription = null, tint = TacticalSky)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("الخطة والتكتيك", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${club.tactics.formation.label} • ${club.tactics.mentality.labelAr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    onClick = onNavigateMarket,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Storefront, contentDescription = null, tint = FloodlightGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("سوق الانتقالات", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${club.squad.size} لاعب • €${club.budgetM.toInt()}M",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Mini League Table
        item {
            Surface(
                onClick = onNavigateLeague,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.hub_mini_table), style = MaterialTheme.typography.titleSmall)
                        Text("عرض الكل", style = MaterialTheme.typography.labelSmall, color = PitchEmerald)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    sortedTable.take(5).forEachIndexed { idx, entry ->
                        val c = career.clubById(entry.clubId) ?: return@forEachIndexed
                        val isMe = c.id == club.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isMe) PitchEmerald.copy(alpha = 0.14f) else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (idx == 0) FloodlightGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(22.dp)
                            )
                            ClubCrestBadge(club = c, size = 24.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = c.nameAr,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isMe) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isMe) PitchEmerald else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${entry.played}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(24.dp)
                            )
                            Text(
                                text = "${entry.points} pts",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Latest Manager Sackings, Transfers & World News
        if (career.newsFeed.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("أحدث أخبار المدربين والانتقالات", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FloodlightGold)
                        career.newsFeed.take(4).forEach { news ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(news.category.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color(news.category.accentHex))
                                    Text(news.headlineAr, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                    Text(news.bodyAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
