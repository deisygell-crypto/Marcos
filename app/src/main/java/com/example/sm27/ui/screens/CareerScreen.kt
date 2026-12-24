package com.example.sm27.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sm27.model.CareerState
import com.example.sm27.ui.components.ClubCrestBadge
import com.example.sm27.ui.components.KpiTile
import com.example.ui.theme.CardCrimson
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.TacticalSky

import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.example.sm27.model.JobOffer
import com.example.sm27.model.SaveSlotMeta
import com.example.ui.theme.StadiumNight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CareerScreen(
    career: CareerState,
    saveSlots: List<SaveSlotMeta>,
    matchSpeed: Int,
    onSetMatchSpeed: (Int) -> Unit,
    onToggleGoalReplay: (Boolean) -> Unit,
    onToggleVarReplay: (Boolean) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onAcceptJobOffer: (JobOffer) -> Result<String>,
    onRejectJobOffer: (JobOffer) -> Unit,
    onRequestJobOffer: () -> Unit,
    onShowMessage: (String) -> Unit,
    onResetCareer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetDialog by remember { mutableStateOf(false) }
    val club = career.userClub
    val ms = career.managerStats
    val h = club.honors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Manager & Club Profile Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    ClubCrestBadge(club = club, size = 56.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(club.nameAr, style = MaterialTheme.typography.titleLarge)
                        Text("المدرب: ${career.managerName} • ${club.leagueName}", style = MaterialTheme.typography.bodySmall, color = PitchEmerald)
                        Text("موسم ${career.seasonLabel} • اليوم ${career.dayNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Manager Career Statistics Record
        item {
            Text("سجل المدير الفني", style = MaterialTheme.typography.titleMedium, color = PitchEmerald)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("مباريات", ms.matches.toString(), TacticalSky, Modifier.weight(1f))
                KpiTile("فوز", ms.wins.toString(), PitchEmerald, Modifier.weight(1f))
                KpiTile("تعادل", ms.draws.toString(), FloodlightGold, Modifier.weight(1f))
                KpiTile("خسارة", ms.losses.toString(), CardCrimson, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KpiTile("نسبة الفوز", "${ms.winRatePct}%", PitchEmerald, Modifier.weight(1f))
                KpiTile("أهداف له", ms.goalsFor.toString(), TacticalSky, Modifier.weight(1f))
                KpiTile("عليه", ms.goalsAgainst.toString(), CardCrimson, Modifier.weight(1f))
            }
        }

        // Club Presidency & Players' Union Summary
        item {
            val pres = career.effectivePresident
            val union = career.effectiveUnion
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (union.strikeRiskPct >= 55) CardCrimson.copy(alpha = 0.7f) else FloodlightGold.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AccountBalance, contentDescription = null, tint = FloodlightGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("الرئاسة: ${pres.nameAr} (${pres.personality.labelAr})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FloodlightGold)
                    }
                    Text(pres.directiveAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("رضا الرئيس", "${pres.approvalPct}%", if (pres.approvalPct >= 55) PitchEmerald else CardCrimson, Modifier.weight(1f))
                        KpiTile("صبر الإدارة", "${pres.patiencePct}%", if (pres.patiencePct >= 50) TacticalSky else CardCrimson, Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Groups, contentDescription = null, tint = TacticalSky, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("نقابة اللاعبين (القائد: ${union.captainName})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TacticalSky)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("قوة النقابة", "${union.powerPct}%", FloodlightGold, Modifier.weight(1f))
                        KpiTile("التلاحم", "${union.unityPct}%", PitchEmerald, Modifier.weight(1f))
                        KpiTile("خطر الإضراب", "${union.strikeRiskPct}%", if (union.strikeRiskPct >= 50) CardCrimson else PitchEmerald, Modifier.weight(1f))
                    }
                }
            }
        }

        // Historical Club Honors & Trophies Record
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, FloodlightGold.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = FloodlightGold, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("السجل التاريخي لبطولات ${club.nameAr} (${h.totalTitles})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FloodlightGold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiTile("الدوري", h.leagueTitles.toString(), FloodlightGold, Modifier.weight(1f))
                        KpiTile("أبطال أوروبا/القارة", h.uclTitles.toString(), TacticalSky, Modifier.weight(1f))
                        KpiTile("الأوروبي", h.uelTitles.toString(), PitchEmerald, Modifier.weight(1f))
                        KpiTile("الكأس", h.domesticCups.toString(), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                    }
                }
            }
        }

        // Match Speed & VAR/Goal Replay Preferences
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Speed, contentDescription = null, tint = PitchEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعدادات المباراة والـ VAR والإعادات", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 4, 6, 8).forEach { sp ->
                            FilterChip(
                                selected = matchSpeed == sp,
                                onClick = { onSetMatchSpeed(sp) },
                                label = { Text("${sp}x", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("إيقاف إعادة تسجيل الهدف تلقائياً", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = career.autoSkipGoalReplay,
                            onCheckedChange = onToggleGoalReplay,
                            colors = SwitchDefaults.colors(checkedTrackColor = PitchEmerald)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("إيقاف إعادة قرار الفار (الاستمرار مباشر)", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = career.autoSkipVarReplay,
                            onCheckedChange = onToggleVarReplay,
                            colors = SwitchDefaults.colors(checkedTrackColor = PitchEmerald)
                        )
                    }
                }
            }
        }

        // Multi-Slot Save & Load System
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Bookmark, contentDescription = null, tint = PitchEmerald)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("الحفظ والاسترجاع (عدة خانات)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PitchEmerald)
                    }
                    val dateFmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }
                    saveSlots.forEach { slot ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.slotName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        if (slot.isEmpty) "خانة فارغة"
                                        else "${slot.clubNameAr} • ج${slot.matchday} • ${dateFmt.format(Date(slot.updatedAt))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (slot.isEmpty) MaterialTheme.colorScheme.onSurfaceVariant else FloodlightGold
                                    )
                                }
                                TextButton(onClick = { onSaveSlot(slot.slotId) }) {
                                    Text("حفظ", color = PitchEmerald, fontWeight = FontWeight.Bold)
                                }
                                if (!slot.isEmpty) {
                                    TextButton(onClick = { onLoadSlot(slot.slotId) }) {
                                        Text("تحميل", color = TacticalSky, fontWeight = FontWeight.Bold)
                                    }
                                    if (slot.slotId != 0) {
                                        TextButton(onClick = { onDeleteSlot(slot.slotId) }) {
                                            Text("مسح", color = CardCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manager Job Offers Market
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, TacticalSky.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WorkOutline, contentDescription = null, tint = TacticalSky)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("عروض تدريب الأندية (${career.jobOffers.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TacticalSky)
                        }
                        TextButton(onClick = onRequestJobOffer) {
                            Text("طلب عرض", color = FloodlightGold, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        "راتبك الحالي: €${career.managerSalaryK}K أسبوعياً • ثقة الإدارة: ${career.boardConfidence}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (career.boardConfidence >= 55) PitchEmerald else CardCrimson
                    )
                    if (career.jobOffers.isEmpty()) {
                        Text("لا توجد عروض حالياً — يمكنك طلب عرض جديد أو انتظار عروض الأندية بعد الجولات.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        career.jobOffers.forEach { offer ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, FloodlightGold.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${offer.clubNameAr} • ${offer.leagueNameAr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FloodlightGold)
                                    Text("راتب €${offer.salaryK}K • ميزانية €${offer.budgetM}M • عقد ${offer.contractYears}س", style = MaterialTheme.typography.labelSmall, color = PitchEmerald)
                                    Text("الهدف: ${offer.objectiveAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onAcceptJobOffer(offer).onSuccess(onShowMessage).onFailure { onShowMessage(it.message.orEmpty()) } },
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                                        ) {
                                            Text("قبول المهمة", color = StadiumNight, fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(onClick = { onRejectJobOffer(offer) }, modifier = Modifier.weight(1f)) {
                                            Text("رفض", color = CardCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manager's Own Trophy Cabinet
        item {
            Text("خزانة البطولات المحققة معك (${career.trophies.size})", style = MaterialTheme.typography.titleMedium, color = FloodlightGold)
        }
        if (career.trophies.isEmpty()) {
            item {
                Text("لم تحقق بطولة بعد مع الفريق — حقق الدوري أو الكأس أو البطولات الأوروبية لتُسجَّل هنا!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(career.trophies) { t ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = FloodlightGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, FloodlightGold)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = FloodlightGold)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.titleAr, style = MaterialTheme.typography.titleSmall, color = FloodlightGold)
                            Text("${t.clubNameAr} • موسم ${t.season}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (t.points > 0) Text("${t.points} نقطة", fontFamily = JetBrainsMonoFamily, color = PitchEmerald)
                    }
                }
            }
        }

        // Reset Career
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = CardCrimson.copy(alpha = 0.2f)),
                border = BorderStroke(1.dp, CardCrimson)
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = CardCrimson)
                Spacer(modifier = Modifier.width(8.dp))
                Text("بدء مسيرة جديدة وإعادة التعيين", color = CardCrimson, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("تأكيد إعادة التعيين") },
            text = { Text("هل أنت متأكد من حذف المسيرة الحالية وبدء مسيرة جديدة من الصفر؟") },
            confirmButton = {
                TextButton(onClick = { showResetDialog = false; onResetCareer() }) {
                    Text("نعم، ابدأ من جديد", color = CardCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
