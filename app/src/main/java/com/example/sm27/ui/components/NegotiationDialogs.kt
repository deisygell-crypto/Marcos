package com.example.sm27.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.sm27.model.Club
import com.example.sm27.model.Player
import com.example.sm27.model.PlayerInstruction
import com.example.sm27.model.PlayerRole
import com.example.ui.theme.CardCrimson
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumNight
import com.example.ui.theme.TacticalSky
import kotlin.math.roundToInt

/**
 * Rich transfer negotiation dialog for rival players (Buy, Release Clause, Loan, Free Pre-Contract Tap-Up).
 */
@Composable
fun RivalNegotiationDialog(
    player: Player,
    club: Club?,
    askingPriceM: Float,
    isWindowOpen: Boolean,
    onBuy: (customBidM: Float) -> Unit,
    onPayReleaseClause: () -> Unit,
    onLoan: () -> Unit,
    onApproachPreContract: () -> Unit,
    onDismiss: () -> Unit
) {
    val clauseM = player.effectiveReleaseClauseM
    val loanFeeM = ((player.valueM * 0.14f) * 10f).roundToInt() / 10f
    var offerBidM by remember(player.id, askingPriceM) { mutableFloatStateOf(askingPriceM) }
    val minBid = (askingPriceM * 0.70f).coerceAtLeast(0.2f)
    val maxBid = (askingPriceM * 1.45f).coerceAtLeast(minBid + 1f)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlayerFaceAvatar(
                        faceSeed = player.faceSeed,
                        countryCode = player.countryCode,
                        kitPrimary = club?.primaryColor ?: PitchEmerald,
                        kitSecondary = club?.secondaryColor ?: Color.White,
                        size = 56.dp,
                        borderColor = FloodlightGold
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(player.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${club?.nameAr ?: "لاعب حر"} • ${player.position.labelAr} • ${player.age}س",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "متبقي في العقد: ${player.contractYears} سنة • الراتب: €${player.wageK}K",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (player.contractYears <= 1) FloodlightGold else TacticalSky
                        )
                    }
                    OvrBadge(player.overall)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiTile("القيمة السوقية", "€${player.valueM}M", PitchEmerald, Modifier.weight(1f))
                    KpiTile("الشرط الجزائي", "€${clauseM}M", CardCrimson, Modifier.weight(1f))
                    KpiTile("الموهبة", player.potential.toString(), TacticalSky, Modifier.weight(1f))
                }

                if (player.preContractClubId != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = PitchEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PitchEmerald)
                    ) {
                        Text(
                            "اتفاق مبدئي نشط! سينتقل مجاناً بنهاية الموسم.",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = PitchEmerald,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Option 1: Negotiable Direct Transfer Offer
                val roundedBid = ((offerBidM * 10f).roundToInt() / 10f)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("عرضك المالي للتفاوض", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "€${roundedBid}M (المطلوب €${askingPriceM}M)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                            color = if (roundedBid >= askingPriceM * 0.95f) PitchEmerald else FloodlightGold
                        )
                    }
                    Slider(
                        value = offerBidM.coerceIn(minBid, maxBid),
                        onValueChange = { offerBidM = it },
                        valueRange = minBid..maxBid,
                        colors = SliderDefaults.colors(thumbColor = PitchEmerald, activeTrackColor = PitchEmerald)
                    )
                }
                Button(
                    onClick = { onBuy(roundedBid); onDismiss() },
                    enabled = isWindowOpen,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                ) {
                    Icon(Icons.Outlined.Handshake, contentDescription = null, tint = StadiumNight, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إرسال عرض شراء (€${roundedBid}M)", color = StadiumNight, fontWeight = FontWeight.Bold)
                }

                // Option 2: Trigger Release Clause
                Button(
                    onClick = { onPayReleaseClause(); onDismiss() },
                    enabled = isWindowOpen,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = CardCrimson)
                ) {
                    Icon(Icons.Outlined.Gavel, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("كسر الشرط الجزائي فوراً (€${clauseM}M)", color = Color.White, fontWeight = FontWeight.Bold)
                }

                // Option 3: Season Loan Move
                Button(
                    onClick = { onLoan(); onDismiss() },
                    enabled = isWindowOpen,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalSky)
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = StadiumNight, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("طلب إعارة لموسم واحد (€${loanFeeM}M)", color = StadiumNight, fontWeight = FontWeight.Bold)
                }

                // Option 4: Tap-up / Free Pre-Contract (Bosman)
                Surface(
                    onClick = { onApproachPreContract(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = FloodlightGold.copy(alpha = if (player.contractYears <= 1) 0.2f else 0.08f),
                    border = BorderStroke(1.dp, if (player.contractYears <= 1) FloodlightGold else MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = if (player.contractYears <= 1) FloodlightGold else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (player.contractYears <= 1) "إقناعه بعدم التجديد والانتقال مجاناً" else "التفاوض السري متاح بآخر سنة عقد فقط",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (player.contractYears <= 1) FloodlightGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                }
            }
        }
    }
}

/**
 * Contract renewal & individual tactical role dialog for the manager's own players.
 * Handles stalling demands, wages, years, release clause, and sign-on bonus.
 */
@Composable
fun OwnPlayerContractDialog(
    player: Player,
    club: Club,
    onRenew: (wageK: Int, years: Int, clauseM: Float, bonusM: Float) -> Unit,
    onAssignRole: (PlayerRole) -> Unit,
    onAssignInstruction: ((PlayerInstruction) -> Unit)? = null,
    onSell: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val startWage = (if (player.stallingDemandWageK > 0) player.stallingDemandWageK else (player.wageK * 1.15f).roundToInt()).toFloat()
    var wageK by remember(player.id) { mutableFloatStateOf(startWage.coerceIn(10f, 500f)) }
    var years by remember(player.id) { mutableIntStateOf(4) }
    var clauseM by remember(player.id) { mutableFloatStateOf(player.effectiveReleaseClauseM.coerceIn(5f, 350f)) }
    var bonusM by remember(player.id) { mutableFloatStateOf(1.5f) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, FloodlightGold.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlayerFaceAvatar(player.faceSeed, player.countryCode, club.primaryColor, club.secondaryColor, size = 50.dp, borderColor = PitchEmerald)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(player.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "${player.position.labelAr} • متبقي ${player.contractYears} سنة • راتب €${player.wageK}K",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (player.contractYears <= 1) CardCrimson else TacticalSky
                        )
                    }
                    OvrBadge(player.overall)
                }

                if (player.contractMood < 0 || player.stallingDemandWageK > 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = CardCrimson.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CardCrimson)
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Warning, contentDescription = null, tint = CardCrimson, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "اللاعب يماطل في التجديد! الطلب المتوقع: €${if (player.stallingDemandWageK > 0) player.stallingDemandWageK else (player.wageK * 1.25f).roundToInt()}K أسبوعياً",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CardCrimson
                            )
                        }
                    }
                }

                // Individual Tactical Role Assignment
                Text("الدور والمهام التكتيكية الفردية", style = MaterialTheme.typography.labelLarge, color = PitchEmerald)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerRole.forGroup(player.position.group).forEach { role ->
                        FilterChip(
                            selected = player.tacticalRole == role,
                            onClick = { onAssignRole(role) },
                            label = { Text(role.labelAr, fontSize = 11.sp) }
                        )
                    }
                }
                Text(player.tacticalRole.descAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (onAssignInstruction != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("تعليمات التحرك الفردية", style = MaterialTheme.typography.labelLarge, color = TacticalSky)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlayerInstruction.entries.forEach { ins ->
                            FilterChip(
                                selected = player.instruction == ins,
                                onClick = { onAssignInstruction(ins) },
                                label = { Text(ins.labelAr, fontSize = 11.sp) }
                            )
                        }
                    }
                    Text(player.instruction.descAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("التفاوض على تمديد العقد", style = MaterialTheme.typography.labelLarge, color = FloodlightGold)

                // Wage slider
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الراتب الأسبوعي", style = MaterialTheme.typography.labelSmall)
                    Text("€${wageK.roundToInt()}K", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = PitchEmerald, fontSize = 12.sp)
                }
                Slider(
                    value = wageK,
                    onValueChange = { wageK = it },
                    valueRange = 10f..480f,
                    colors = SliderDefaults.colors(thumbColor = PitchEmerald, activeTrackColor = PitchEmerald)
                )

                // Release Clause slider
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("الشرط الجزائي", style = MaterialTheme.typography.labelSmall)
                    Text("€${clauseM.roundToInt()}M", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = CardCrimson, fontSize = 12.sp)
                }
                Slider(
                    value = clauseM,
                    onValueChange = { clauseM = it },
                    valueRange = 5f..350f,
                    colors = SliderDefaults.colors(thumbColor = CardCrimson, activeTrackColor = CardCrimson)
                )

                // Years chips
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("المدة:", style = MaterialTheme.typography.labelSmall)
                    listOf(2, 3, 4, 5).forEach { y ->
                        FilterChip(selected = years == y, onClick = { years = y }, label = { Text("${y}س", fontSize = 11.sp) })
                    }
                }

                // Sign-on bonus chips
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("مكافأة:", style = MaterialTheme.typography.labelSmall)
                    listOf(0f, 1.5f, 4f, 8f).forEach { b ->
                        FilterChip(selected = bonusM == b, onClick = { bonusM = b }, label = { Text("€${b}M", fontSize = 11.sp) })
                    }
                }

                Button(
                    onClick = { onRenew(wageK.roundToInt(), years, clauseM.roundToInt().toFloat(), bonusM); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = FloodlightGold)
                ) {
                    Text("إرسال عرض التجديد", color = StadiumNight, fontWeight = FontWeight.Bold)
                }

                if (onSell != null) {
                    TextButton(onClick = { onSell(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                        Text("عرض اللاعب للبيع (€${((player.valueM * 0.92f) * 10f).roundToInt() / 10f}M)", color = CardCrimson)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                }
            }
        }
    }
}
