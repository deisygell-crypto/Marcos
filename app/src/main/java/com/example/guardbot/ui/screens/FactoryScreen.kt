package com.example.guardbot.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.guardbot.data.BotPreferences
import com.example.guardbot.factory.FactoryTelemetry
import com.example.guardbot.factory.data.BotType
import com.example.guardbot.factory.data.FactoryBotEntity
import com.example.guardbot.telegram.EngineStatus
import com.example.guardbot.ui.components.SectionHeader
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.GuardAmberBright
import com.example.ui.theme.GuardCrimsonBright
import com.example.ui.theme.MonoIdFamily
import com.example.ui.theme.ShieldEmeraldBright
import com.example.ui.theme.TelegramCyanBright

@Composable
fun FactoryScreen(
    prefs: BotPreferences,
    telemetry: FactoryTelemetry,
    bots: List<FactoryBotEntity>,
    isBusy: Boolean,
    onSaveMasterToken: (String) -> Unit,
    onStartAll: () -> Unit,
    onStopMaster: () -> Unit,
    onClearMaster: () -> Unit,
    onSetMaintenance: (Boolean) -> Unit,
    onSetPublicMode: (Boolean) -> Unit,
    onSetQuota: (Int) -> Unit,
    onSaveForceSub: (Boolean, String, String) -> Unit,
    onCreateChildBot: (String, BotType, () -> Unit) -> Unit,
    onToggleChildBot: (FactoryBotEntity) -> Unit,
    onRestartChildBot: (FactoryBotEntity) -> Unit,
    onOpenBot: (Long) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDevDialog by remember { mutableStateOf(false) }
    var masterTokenInput by remember(prefs.factoryMasterToken) { mutableStateOf(prefs.factoryMasterToken) }
    var selectedFilter by remember { mutableStateOf<BotType?>(null) }

    val filteredBots = remember(bots, selectedFilter) {
        if (selectedFilter == null) bots else bots.filter { it.parsedType == selectedFilter }
    }

    val masterStatusColor = when (telemetry.masterStatus) {
        EngineStatus.RUNNING -> ShieldEmeraldBright
        EngineStatus.CONNECTING, EngineStatus.RECONNECTING -> GuardAmberBright
        EngineStatus.ERROR -> GuardCrimsonBright
        EngineStatus.STOPPED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Master Factory Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_bot_profile,
                    contentDescription = "صورة مصنع البوتات",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxWidth().height(210.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF070C14).copy(alpha = 0.40f),
                                    Color(0xFF070C14).copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = when (telemetry.masterStatus) {
                                EngineStatus.RUNNING -> "المصنع متصل 24/7"
                                EngineStatus.CONNECTING -> "جاري الاتصال..."
                                EngineStatus.RECONNECTING -> "إعادة الاتصال..."
                                EngineStatus.ERROR -> "خطأ في التوكن"
                                EngineStatus.STOPPED -> "متوقف"
                            },
                            color = masterStatusColor
                        )
                        if (telemetry.masterPingMs > 0 && telemetry.masterStatus == EngineStatus.RUNNING) {
                            Text(
                                text = "\u2066${telemetry.masterPingMs} ms\u2069",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = MonoIdFamily,
                                color = ShieldEmeraldBright
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = TelegramCyanBright.copy(alpha = 0.22f)) {
                            Icon(Icons.Filled.Factory, contentDescription = null, tint = TelegramCyanBright, modifier = Modifier.padding(10.dp).size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مصنع البوتات الشامل",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            val subtitle = if (prefs.factoryMasterUsername.isNotBlank()) {
                                "\u2066@${prefs.factoryMasterUsername}\u2069 • ${telemetry.activeChildCount}/${bots.size} بوت نشط"
                            } else {
                                "10 أصناف حقيقية • استضافة دائمة حتى بعد إطفاء الشاشة"
                            }
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        }
                    }

                    if (!telemetry.masterError.isNullOrBlank()) {
                        Text(telemetry.masterError, style = MaterialTheme.typography.labelSmall, color = GuardCrimsonBright)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("factory_create_bot_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ShieldEmeraldBright, contentColor = Color(0xFF04140F))
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("صنع بوت جديد", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showDevDialog = true },
                            modifier = Modifier.height(48.dp).testTag("factory_dev_settings_button"),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إدارة", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Master Factory Token Connection Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ربط بوت المصنع الرئيسي (اختياري للصنع عبر تلجرام)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "أضف توكن بوت خاص من @BotFather ليصنع لك وللمستخدمين بوتات حقيقية تلقائياً عبر تلجرام، أو اصنعها مباشرة من زر «صنع بوت جديد» بالأعلى.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = masterTokenInput,
                        onValueChange = { masterTokenInput = it },
                        label = { Text("توكن بوت المصنع الرئيسي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("factory_master_token_input")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveMasterToken(masterTokenInput) },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("factory_save_master_button")
                        ) {
                            if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            else {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("حفظ وتشغيل", maxLines = 1)
                            }
                        }
                        if (prefs.factoryMasterToken.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    if (telemetry.masterStatus == EngineStatus.STOPPED) onStartAll() else onStopMaster()
                                },
                                modifier = Modifier.height(48.dp).testTag("factory_toggle_master_button")
                            ) {
                                Icon(
                                    if (telemetry.masterStatus == EngineStatus.STOPPED) Icons.Filled.PlayArrow else Icons.Filled.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (telemetry.masterStatus == EngineStatus.STOPPED) "تشغيل" else "إيقاف", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Quick 10 Bot Types Strip
        item {
            SectionHeader("أصناف البوتات الحقيقية (${BotType.entries.size})")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("الكل (${bots.size})") },
                        modifier = Modifier.height(48.dp)
                    )
                }
                items(BotType.entries) { type ->
                    val count = bots.count { it.parsedType == type }
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = { selectedFilter = if (selectedFilter == type) null else type },
                        label = { Text("${type.emoji} ${type.shortTitleAr}${if (count > 0) " ($count)" else ""}") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Child Bots List
        if (filteredBots.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = TelegramCyanBright, modifier = Modifier.size(40.dp))
                        Text("لا توجد بوتات مصنوعة بعد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "اضغط «صنع بوت جديد» لاختيار أي صنف من الأصناف الـ 10 الحقيقية وتشغيله فوراً على هاتفك 24/7.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredBots, key = { it.botId }) { bot ->
                val state = telemetry.childStates[bot.botId]
                val statusColor = when (state?.status) {
                    EngineStatus.RUNNING -> ShieldEmeraldBright
                    EngineStatus.CONNECTING, EngineStatus.RECONNECTING -> GuardAmberBright
                    EngineStatus.ERROR -> GuardCrimsonBright
                    else -> if (bot.isEnabled) GuardAmberBright else MaterialTheme.colorScheme.onSurfaceVariant
                }
                val statusLabel = when {
                    !bot.isEnabled -> "متوقف"
                    state?.status == EngineStatus.RUNNING -> "نشط • ${state.pingMs}ms"
                    state?.status == EngineStatus.RECONNECTING -> "إعادة اتصال"
                    state?.status == EngineStatus.CONNECTING -> "يتصل..."
                    state?.status == EngineStatus.ERROR -> "خطأ"
                    else -> "جاهز للتشغيل"
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenBot(bot.botId) }
                        .testTag("factory_bot_card_${bot.botId}"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Text(bot.parsedType.emoji, style = MaterialTheme.typography.headlineSmall)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(bot.firstName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("\u2066@${bot.username}\u2069 • ${bot.parsedType.shortTitleAr}", style = MaterialTheme.typography.bodySmall, color = TelegramCyanBright)
                                }
                            }
                            StatusPill(statusLabel, statusColor)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "المشتركين: ${bot.totalUsers}  •  الرسائل: ${bot.totalMessages}  •  الأفعال: ${bot.totalActions}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onRestartChildBot(bot) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "إعادة تشغيل البوت", tint = TelegramCyanBright)
                                }
                                Switch(
                                    checked = bot.isEnabled,
                                    onCheckedChange = { onToggleChildBot(bot) },
                                    modifier = Modifier.testTag("factory_bot_switch_${bot.botId}")
                                )
                            }
                        }

                        if (!bot.lastError.isNullOrBlank()) {
                            Text("⚠️ ${bot.lastError}", style = MaterialTheme.typography.labelSmall, color = GuardCrimsonBright, maxLines = 2)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateFactoryBotDialog(
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onCreate = { token, type ->
                onCreateChildBot(token, type) { showCreateDialog = false }
            }
        )
    }

    if (showDevDialog) {
        FactoryDevSettingsDialog(
            prefs = prefs,
            onDismiss = { showDevDialog = false },
            onSetMaintenance = onSetMaintenance,
            onSetPublicMode = onSetPublicMode,
            onSetQuota = onSetQuota,
            onSaveForceSub = onSaveForceSub,
            onClearMaster = onClearMaster
        )
    }
}

@Composable
private fun CreateFactoryBotDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, BotType) -> Unit
) {
    var token by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(BotType.GUARD) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("صنع بوت حقيقي جديد", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1) اختر نوع البوت (10 أصناف):", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BotType.entries) { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text("${type.emoji} ${type.shortTitleAr}") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text(selectedType.descriptionAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("2) توكن البوت من @BotFather") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_child_token_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(token, selectedType) },
                enabled = !isBusy && token.isNotBlank(),
                modifier = Modifier.height(48.dp).testTag("create_child_confirm_button")
            ) {
                if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("إنشاء وتشغيل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("إلغاء") }
        }
    )
}

@Composable
private fun FactoryDevSettingsDialog(
    prefs: BotPreferences,
    onDismiss: () -> Unit,
    onSetMaintenance: (Boolean) -> Unit,
    onSetPublicMode: (Boolean) -> Unit,
    onSetQuota: (Int) -> Unit,
    onSaveForceSub: (Boolean, String, String) -> Unit,
    onClearMaster: () -> Unit
) {
    var fsEnabled by remember(prefs) { mutableStateOf(prefs.factoryForceSubEnabled) }
    var fsChannel by remember(prefs) { mutableStateOf(prefs.factoryForceSubChannel) }
    var fsUrl by remember(prefs) { mutableStateOf(prefs.factoryForceSubUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إعدادات مطور المصنع", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("المصنع مفتوح (غير صيانة)")
                    Switch(checked = prefs.factoryEnabled, onCheckedChange = onSetMaintenance)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("متاح لجميع المستخدمين")
                    Switch(checked = prefs.factoryPublicMode, onCheckedChange = onSetPublicMode)
                }
                Text("الحد الأقصى للبوتات لكل مستخدم:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 5, 10).forEach { q ->
                        FilterChip(
                            selected = prefs.factoryMaxBotsPerUser == q,
                            onClick = { onSetQuota(q) },
                            label = { Text("$q") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("اشتراك إجباري للمصنع")
                    Switch(checked = fsEnabled, onCheckedChange = { fsEnabled = it })
                }
                OutlinedTextField(
                    value = fsChannel,
                    onValueChange = { fsChannel = it },
                    label = { Text("رابط أو @معرف قناة المصنع") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fsUrl,
                    onValueChange = { fsUrl = it },
                    label = { Text("رابط دعوة القناة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (prefs.factoryMasterToken.isNotBlank()) {
                    TextButton(onClick = { onClearMaster(); onDismiss() }, colors = ButtonDefaults.textButtonColors(contentColor = GuardCrimsonBright)) {
                        Text("فصل توكن بوت المصنع الرئيسي")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveForceSub(fsEnabled, fsChannel, fsUrl); onDismiss() },
                modifier = Modifier.height(48.dp)
            ) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("إغلاق") }
        }
    )
}
