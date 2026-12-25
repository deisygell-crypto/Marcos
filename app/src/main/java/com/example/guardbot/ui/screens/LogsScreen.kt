package com.example.guardbot.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.guardbot.data.ModerationLogEntity
import com.example.guardbot.ui.components.EmptyStateCard
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.GuardAmberBright
import com.example.ui.theme.GuardCrimsonBright
import com.example.ui.theme.MonoIdFamily
import com.example.ui.theme.ShieldEmeraldBright
import com.example.ui.theme.TelegramCyanBright
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogsScreen(
    logs: List<ModerationLogEntity>,
    onClearLogs: () -> Unit
) {
    var filter by remember { mutableStateOf("الكل") }
    val filters = listOf("الكل", "DELETE", "BAN", "MUTE", "WARN", "WELCOME", "ERROR")
    val fmt = remember { SimpleDateFormat("HH:mm:ss  MM/dd", Locale.US) }

    val filtered = remember(logs, filter) {
        if (filter == "الكل") logs else logs.filter { it.actionType == filter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("سجل الحماية المباشر", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "جميع العمليات مفهرسة حسب كل مجموعة (${logs.size})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (logs.isNotEmpty()) {
                IconButton(onClick = onClearLogs) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "مسح السجل", tint = GuardCrimsonBright)
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(actionLabelAr(f)) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.History,
                title = "السجل فارغ حالياً",
                description = "عند قيام البوت بحذف رسالة أو حظر مخالف أو إرسال ترحيب ستظهر التفاصيل هنا فوراً.",
                modifier = Modifier.padding(top = 12.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { log ->
                    val accent = actionColor(log.actionType)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(actionLabelAr(log.actionType), accent, showDot = false)
                                Text(
                                    text = fmt.format(Date(log.timestamp)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoIdFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(log.details, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = log.chatTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TelegramCyanBright
                                )
                                if (log.chatId != 0L) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "(${log.chatId})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoIdFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun actionLabelAr(type: String): String = when (type) {
    "الكل" -> "الكل"
    "DELETE" -> "حذف"
    "WARN" -> "تحذير"
    "MUTE" -> "كتم"
    "UNMUTE" -> "فك كتم"
    "KICK" -> "طرد"
    "BAN" -> "حظر"
    "UNBAN" -> "فك حظر"
    "WELCOME" -> "ترحيب"
    "CAPTCHA" -> "كابتشا"
    "JOIN" -> "انضمام"
    "LEAVE" -> "مغادرة"
    "LOCK" -> "قفل"
    "SYSTEM" -> "النظام"
    "ERROR" -> "خطأ"
    else -> type
}

private fun actionColor(type: String): Color = when (type) {
    "BAN", "KICK", "ERROR" -> GuardCrimsonBright
    "MUTE", "WARN", "LOCK" -> GuardAmberBright
    "WELCOME", "CAPTCHA", "UNBAN", "UNMUTE" -> ShieldEmeraldBright
    else -> TelegramCyanBright
}
