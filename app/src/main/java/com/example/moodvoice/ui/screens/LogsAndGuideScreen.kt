package com.example.moodvoice.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodvoice.model.BotLogEntry
import com.example.ui.theme.VoiceBorder
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoiceDanger
import com.example.ui.theme.VoiceEmerald
import com.example.ui.theme.VoiceGold
import com.example.ui.theme.VoiceMonoFamily
import com.example.ui.theme.VoiceSurface
import com.example.ui.theme.VoiceTextSecondary

@Composable
fun LogsAndGuideScreen(
    logs: List<BotLogEntry>,
    onClearLogs: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick BotFather guide
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoiceSurface,
                border = BorderStroke(1.dp, VoiceGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.HelpOutline, contentDescription = null, tint = VoiceGold)
                        Text("خطوات تشغيل البوت في دقيقة واحدة", style = MaterialTheme.typography.titleMedium, color = VoiceGold)
                    }
                    GuideStep("1", "افتح @BotFather في تليجرام وأرسل /newbot واتبع الخطوات للحصول على Token.")
                    GuideStep("2", "الصق التوكن داخل تبويب «البوت» واضغط «تشغيل في الخلفية».")
                    GuideStep("3", "افتح بوتك في تليجرام وأرسل /start أو أي نص: سيطلب منك اختيار اللهجة ثم صوت الفتاة، ويرسل لك البصمة الصوتية جاهزة!")
                    GuideStep("4", "أضف حزمك الصوتية الجاهزة من تبويب «الحزم»، ويمكن للأعضاء طلبها في تليجرام بأمر /packs أو كتابة اسم المقطع مباشرة.")
                    GuideStep("5", "لاستنساخ نبرة صوتك: أرسل بصمة صوتية (10–30ث) مباشرة للبوت أو أرسل /clone ثم اضغط استنساخ عبر ElevenLabs أو خادمك.")
                    GuideStep("6", "ملاحظة: يجب ألا يعمل نفس التوكن على تطبيق أو سيرفر آخر في نفس الوقت لتجنّب خطأ Conflict.")
                }
            }
        }

        // Live logs header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Terminal, contentDescription = null, tint = VoiceCyan)
                    Text("سجل نشاط البوت المباشر", style = MaterialTheme.typography.titleLarge)
                }
                if (logs.isNotEmpty()) {
                    IconButton(onClick = onClearLogs, modifier = Modifier.testTag("clear_logs_button")) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "مسح السجل", tint = VoiceDanger)
                    }
                }
            }
        }

        if (logs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VoiceSurface,
                    border = BorderStroke(1.dp, VoiceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد أحداث مسجّلة بعد — شغّل البوت وستظهر هنا كل الرسائل والبصمات المرسلة لحظياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VoiceTextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(logs, key = { it.id }) { entry ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VoiceSurface,
                    border = BorderStroke(
                        0.8.dp,
                        if (entry.isError) VoiceDanger.copy(alpha = 0.5f) else VoiceBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = entry.timeLabel,
                                fontFamily = VoiceMonoFamily,
                                fontSize = 11.sp,
                                color = if (entry.isError) VoiceDanger else VoiceEmerald
                            )
                        }
                        Text(
                            text = entry.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (entry.isError) VoiceDanger else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideStep(number: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = VoiceCyan.copy(alpha = 0.16f),
            modifier = Modifier.size(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(number, fontFamily = VoiceMonoFamily, fontSize = 11.sp, color = VoiceCyan)
                }
            }
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
    }
}
