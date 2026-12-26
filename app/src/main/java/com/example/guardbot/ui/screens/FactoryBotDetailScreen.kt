package com.example.guardbot.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.guardbot.factory.data.BotType
import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.factory.data.FactoryItemEntity
import com.example.guardbot.factory.data.FactoryLogEntity
import com.example.guardbot.ui.components.SectionHeader
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.GuardCrimsonBright
import com.example.ui.theme.ShieldEmeraldBright
import com.example.ui.theme.TelegramCyanBright

@Composable
fun FactoryBotDetailScreen(
    bot: FactoryBotEntity,
    products: List<FactoryItemEntity>,
    buttons: List<FactoryItemEntity>,
    bannedWords: List<FactoryItemEntity>,
    replies: List<FactoryItemEntity>,
    notes: List<FactoryItemEntity>,
    logs: List<FactoryLogEntity>,
    onBack: () -> Unit,
    onToggleEnabled: () -> Unit,
    onRestart: () -> Unit,
    onUpdateBot: (FactoryBotEntity) -> Unit,
    onDeleteBot: () -> Unit,
    onAddItem: (String, String, String, String, String, String) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    BackHandler { onBack() }

    var welcomeText by remember(bot.botId, bot.welcomeText) { mutableStateOf(bot.welcomeText) }
    var fsEnabled by remember(bot.botId, bot.forceSubEnabled) { mutableStateOf(bot.forceSubEnabled) }
    var fsChannel by remember(bot.botId, bot.forceSubChannel) { mutableStateOf(bot.forceSubChannel) }
    var fsUrl by remember(bot.botId, bot.forceSubUrl) { mutableStateOf(bot.forceSubUrl) }
    var signature by remember(bot.botId, bot.channelSignature) { mutableStateOf(bot.channelSignature) }

    var itemA by remember { mutableStateOf("") }
    var itemB by remember { mutableStateOf("") }
    var itemC by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("factory_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Column {
                        Text("${bot.parsedType.emoji} ${bot.firstName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("\u2066@${bot.username}\u2069 • ${bot.parsedType.shortTitleAr}", style = MaterialTheme.typography.bodySmall, color = TelegramCyanBright)
                    }
                }
                StatusPill(if (bot.isEnabled) "نشط 24/7" else "متوقف", if (bot.isEnabled) ShieldEmeraldBright else GuardCrimsonBright)
            }
        }

        // Control Actions
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onToggleEnabled,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("factory_detail_toggle"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (bot.isEnabled) GuardCrimsonBright else ShieldEmeraldBright,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (bot.isEnabled) "إيقاف البوت" else "تشغيل البوت", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onRestart, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = "إعادة تشغيل")
                    Spacer(Modifier.width(4.dp))
                    Text("إعادة")
                }
                IconButton(onClick = onDeleteBot, modifier = Modifier.testTag("factory_detail_delete")) {
                    Icon(Icons.Filled.Delete, contentDescription = "حذف البوت نهائياً", tint = GuardCrimsonBright)
                }
            }
        }

        // Stats Summary
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    StatCell("المشتركين", bot.totalUsers.toString())
                    StatCell("الرسائل", bot.totalMessages.toString())
                    StatCell("الأفعال", bot.totalActions.toString())
                }
            }
        }

        // Welcome & Force-Sub Settings
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الترحيب والاشتراك الإجباري المعزول", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = welcomeText,
                        onValueChange = { welcomeText = it },
                        label = { Text("رسالة الترحيب ({mention} {name} {bot})") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    if (bot.parsedType == BotType.CHANNEL_MANAGER) {
                        OutlinedTextField(
                            value = signature,
                            onValueChange = { signature = it },
                            label = { Text("توقيع القناة التلقائي") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تفعيل الاشتراك الإجباري")
                        Switch(checked = fsEnabled, onCheckedChange = { fsEnabled = it })
                    }
                    OutlinedTextField(
                        value = fsChannel,
                        onValueChange = { fsChannel = it },
                        label = { Text("معرف أو رابط القناة (@channel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fsUrl,
                        onValueChange = { fsUrl = it },
                        label = { Text("رابط الدعوة (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onUpdateBot(
                                bot.copy(
                                    welcomeText = welcomeText.trim(),
                                    forceSubEnabled = fsEnabled,
                                    forceSubChannel = fsChannel.trim(),
                                    forceSubUrl = fsUrl.trim(),
                                    channelSignature = signature.trim()
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("حفظ إعدادات البوت") }
                }
            }
        }

        // Dynamic Type-Specific Manager
        when (bot.parsedType) {
            BotType.STORE -> {
                item {
                    ItemEditorCard(
                        title = "إضافة منتج للمتجر",
                        labelA = "اسم المنتج",
                        labelB = "السعر (مثال: 10$)",
                        labelC = "الوصف",
                        valueA = itemA, valueB = itemB, valueC = itemC,
                        onA = { itemA = it }, onB = { itemB = it }, onC = { itemC = it },
                        onAdd = {
                            onAddItem("PRODUCT", itemA, itemA, itemC, "", itemB)
                            itemA = ""; itemB = ""; itemC = ""
                        }
                    )
                }
                items(products, key = { it.id }) { p ->
                    ItemRow("🛍 ${p.title} — ${p.price}", p.body) { onDeleteItem(p.id) }
                }
            }
            BotType.MENU_BUILDER -> {
                item {
                    ItemEditorCard(
                        title = "إضافة زر تفاعلي",
                        labelA = "اسم الزر",
                        labelB = "رابط (https://...) أو نص الرسالة",
                        labelC = null,
                        valueA = itemA, valueB = itemB, valueC = "",
                        onA = { itemA = it }, onB = { itemB = it }, onC = {},
                        onAdd = {
                            val isUrl = itemB.startsWith("http") || itemB.startsWith("t.me/")
                            val url = if (itemB.startsWith("t.me/")) "https://$itemB" else itemB
                            onAddItem("BUTTON", itemA, itemA, if (isUrl) "" else itemB, if (isUrl) url else "", "")
                            itemA = ""; itemB = ""
                        }
                    )
                }
                items(buttons, key = { it.id }) { b ->
                    ItemRow("🔘 ${b.title}", b.extra.ifBlank { b.body }) { onDeleteItem(b.id) }
                }
            }
            BotType.GUARD, BotType.CHANNEL_MANAGER -> {
                item {
                    ItemEditorCard(
                        title = "إضافة كلمة ممنوعة",
                        labelA = "الكلمة الممنوعة",
                        labelB = null,
                        labelC = null,
                        valueA = itemA, valueB = "", valueC = "",
                        onA = { itemA = it }, onB = {}, onC = {},
                        onAdd = {
                            onAddItem("BANNED", itemA, itemA, "", "", "")
                            itemA = ""
                        }
                    )
                }
                items(bannedWords, key = { it.id }) { w ->
                    ItemRow("🚫 ${w.keyText}", "") { onDeleteItem(w.id) }
                }
                if (bot.parsedType == BotType.GUARD) {
                    items(replies, key = { it.id }) { r ->
                        ItemRow("💬 ${r.keyText}", r.body) { onDeleteItem(r.id) }
                    }
                }
            }
            BotType.SAVER -> {
                item { SectionHeader("المحفوظات (${notes.size})") }
                items(notes, key = { it.id }) { n ->
                    ItemRow("📝 كود: ${n.keyText} (${n.counter} مشاهدة)", n.body.ifBlank { n.fileType }) { onDeleteItem(n.id) }
                }
            }
            else -> Unit
        }

        // Isolated Logs
        item { SectionHeader("سجل البوت المباشر (${logs.size})") }
        if (logs.isEmpty()) {
            item { Text("لا توجد أحداث مسجلة بعد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(logs.take(30), key = { it.id }) { log ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "[${log.level}] ${log.message}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TelegramCyanBright)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ItemEditorCard(
    title: String,
    labelA: String,
    labelB: String?,
    labelC: String?,
    valueA: String,
    valueB: String,
    valueC: String,
    onA: (String) -> Unit,
    onB: (String) -> Unit,
    onC: (String) -> Unit,
    onAdd: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = valueA, onValueChange = onA, label = { Text(labelA) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (labelB != null) {
                OutlinedTextField(value = valueB, onValueChange = onB, label = { Text(labelB) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            if (labelC != null) {
                OutlinedTextField(value = valueC, onValueChange = onC, label = { Text(labelC) }, modifier = Modifier.fillMaxWidth())
            }
            Button(
                onClick = onAdd,
                enabled = valueA.isNotBlank() && (labelB == null || valueB.isNotBlank()),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("إضافة")
            }
        }
    }
}

@Composable
private fun ItemRow(title: String, subtitle: String, onDelete: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = GuardCrimsonBright)
            }
        }
    }
}
