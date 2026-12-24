package com.example.sm27.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.sm27.model.Club
import com.example.sm27.model.Player
import com.example.ui.theme.CardCrimson
import com.example.ui.theme.FloodlightGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.TacticalSky

@Composable
fun ClubCrestBadge(
    club: Club,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    ClubCrestBadgeRaw(
        shortCode = club.shortCode,
        primary = club.primaryColor,
        secondary = club.secondaryColor,
        size = size,
        modifier = modifier
    )
}

@Composable
fun ClubCrestBadgeRaw(
    shortCode: String,
    primary: Color,
    secondary: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val textColor = if (primary.luminance() > 0.58f) Color(0xFF0B1319) else Color(0xFFF8FAFC)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                lineTo(w * 0.92f, h * 0.19f)
                lineTo(w * 0.86f, h * 0.66f)
                quadraticTo(w * 0.72f, h * 0.87f, w * 0.5f, h * 0.96f)
                quadraticTo(w * 0.28f, h * 0.87f, w * 0.14f, h * 0.66f)
                lineTo(w * 0.08f, h * 0.19f)
                close()
            }
            drawPath(path = path, color = primary)

            val pattern = ((shortCode.hashCode() + primary.hashCode()) and 0x7FFFFFFF) % 5
            val accent = secondary.copy(alpha = 0.34f)
            when (pattern) {
                0 -> { // Diagonal sash
                    val sash = Path().apply {
                        moveTo(w * 0.14f, h * 0.22f)
                        lineTo(w * 0.86f, h * 0.70f)
                        lineTo(w * 0.78f, h * 0.80f)
                        lineTo(w * 0.12f, h * 0.36f)
                        close()
                    }
                    drawPath(path = sash, color = accent)
                }
                1 -> { // Vertical center stripe
                    val stripe = Path().apply {
                        moveTo(w * 0.38f, h * 0.10f)
                        lineTo(w * 0.62f, h * 0.10f)
                        lineTo(w * 0.62f, h * 0.90f)
                        lineTo(w * 0.38f, h * 0.90f)
                        close()
                    }
                    drawPath(path = stripe, color = accent)
                }
                2 -> { // Split halves
                    val half = Path().apply {
                        moveTo(w * 0.5f, h * 0.04f)
                        lineTo(w * 0.92f, h * 0.19f)
                        lineTo(w * 0.86f, h * 0.66f)
                        quadraticTo(w * 0.72f, h * 0.87f, w * 0.5f, h * 0.96f)
                        close()
                    }
                    drawPath(path = half, color = accent)
                }
                3 -> { // Double hoops
                    val hoop1 = Path().apply {
                        moveTo(w * 0.10f, h * 0.30f)
                        lineTo(w * 0.90f, h * 0.30f)
                        lineTo(w * 0.88f, h * 0.42f)
                        lineTo(w * 0.12f, h * 0.42f)
                        close()
                    }
                    val hoop2 = Path().apply {
                        moveTo(w * 0.15f, h * 0.58f)
                        lineTo(w * 0.85f, h * 0.58f)
                        lineTo(w * 0.81f, h * 0.70f)
                        lineTo(w * 0.19f, h * 0.70f)
                        close()
                    }
                    drawPath(path = hoop1, color = accent)
                    drawPath(path = hoop2, color = accent)
                }
                else -> { // Classic chevron
                    val chev = Path().apply {
                        moveTo(w * 0.12f, h * 0.42f)
                        lineTo(w * 0.5f, h * 0.64f)
                        lineTo(w * 0.88f, h * 0.42f)
                        lineTo(w * 0.86f, h * 0.56f)
                        lineTo(w * 0.5f, h * 0.78f)
                        lineTo(w * 0.14f, h * 0.56f)
                        close()
                    }
                    drawPath(path = chev, color = accent)
                }
            }
            drawPath(path = path, color = secondary, style = Stroke(width = w * 0.06f))
        }
        Text(
            text = shortCode.take(3),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.25f).sp
            ),
            color = textColor
        )
    }
}

@Composable
fun OvrBadge(ovr: Int, modifier: Modifier = Modifier) {
    val bg = when {
        ovr >= 88 -> FloodlightGold
        ovr >= 83 -> PitchEmerald
        ovr >= 78 -> TacticalSky
        else -> MaterialTheme.colorScheme.outline
    }
    val fg = if (ovr >= 78) Color(0xFF071015) else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ovr.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = fg
        )
    }
}

@Composable
fun FormDots(form: List<String>, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        form.takeLast(5).forEach { res ->
            val color = when (res) {
                "W" -> PitchEmerald
                "D" -> FloodlightGold
                else -> CardCrimson
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun KpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PlayerDetailDialog(
    player: Player,
    clubName: String,
    kitPrimary: Color = PitchEmerald,
    kitSecondary: Color = Color.White,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlayerFaceAvatar(
                        faceSeed = player.faceSeed,
                        countryCode = player.countryCode,
                        kitPrimary = kitPrimary,
                        kitSecondary = kitSecondary,
                        size = 58.dp,
                        borderColor = FloodlightGold.copy(alpha = 0.7f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "$clubName • ${player.position.labelAr} • ${player.nationality}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${player.squadTier.labelAr} • ${player.age} سنة • #${player.shirtNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalSky
                        )
                    }
                    OvrBadge(ovr = player.overall)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiTile(label = "القيمة", value = "€${player.valueM}M", accent = FloodlightGold, modifier = Modifier.weight(1f))
                    KpiTile(label = "الموهبة", value = player.potential.toString(), accent = TacticalSky, modifier = Modifier.weight(1f))
                    KpiTile(label = "اللياقة", value = "${player.stamina}%", accent = PitchEmerald, modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(14.dp))
                AttributeRow("السرعة", player.pace)
                AttributeRow("التسديد", player.shooting)
                AttributeRow("التمرير", player.passing)
                AttributeRow("المراوغة", player.dribbling)
                AttributeRow("الدفاع", player.defending)
                AttributeRow("البدنية", player.physical)

                Spacer(modifier = Modifier.height(10.dp))
                if (player.isInjured) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = CardCrimson.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, CardCrimson)
                    ) {
                        Text(
                            text = "مصاب: ${player.injuryReason} • متبقي ${player.injuredDays} يوم",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CardCrimson,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (player.age < 33 && player.overall < 100) "تقدم التطوير نحو ${player.overall + 1} (حتى 100 قبل عمر 33)"
                        else if (player.overall >= 100) "وصل للذروة القصوى (100 OVR)"
                        else "توقف التطوير (عمر 33+)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (player.age < 33) PitchEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (player.age < 33 && player.overall < 100) "${player.devProgress}%" else "—",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                        color = PitchEmerald
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { if (player.overall >= 100) 1f else if (player.age < 33) player.devProgress / 100f else 0f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = PitchEmerald,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "إحصائيات الموسم: ${player.seasonApps} مباراة • ${player.seasonGoals} هدف • ${player.seasonAssists} أسيست",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إغلاق")
                    }
                    if (primaryActionLabel != null && onPrimaryAction != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onPrimaryAction()
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald)
                        ) {
                            Text(primaryActionLabel, color = Color(0xFF071015), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttributeRow(label: String, value: Int) {
    val barColor = when {
        value >= 86 -> FloodlightGold
        value >= 78 -> PitchEmerald
        value >= 68 -> TacticalSky
        else -> MaterialTheme.colorScheme.outline
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp)
        )
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = barColor,
            modifier = Modifier.width(26.dp)
        )
    }
}
