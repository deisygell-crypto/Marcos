package com.example.guardbot.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.guardbot.data.BotPreferences
import com.example.guardbot.data.GlobalDevEntity
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.GuardAmberBright
import com.example.ui.theme.GuardCrimsonBright
import com.example.ui.theme.MonoIdFamily
import com.example.ui.theme.ShieldEmeraldBright

@Composable
fun SettingsScreen(
    prefs: BotPreferences,
    globalDevs: List<GlobalDevEntity>,
    forceSubTestResult: Pair<Boolean, String>?,
    isTestingForceSub: Boolean,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetAutoBoot: (Boolean) -> Unit,
    onSetChannelUrl: (String) -> Unit,
    onSaveGlobalForceSub: (Boolean, String, String) -> Unit,
    onTestGlobalForceSub: (String, String) -> Unit,
    onAddGlobalDev: (String, String) -> Unit,
    onRemoveGlobalDev: (Long) -> Unit,
    onResetBot: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    var isIgnoringBattery by remember {
        mutableStateOf(powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true)
    }

    DisposableEffect(lifecycleOwner, powerManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isIgnoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var channelUrl by remember(prefs.welcomeDefaultChannelUrl) { mutableStateOf(prefs.welcomeDefaultChannelUrl) }
    var fsEnabled by remember(prefs.globalForceSubEnabled) { mutableStateOf(prefs.globalForceSubEnabled) }
    var fsChannel by remember(prefs.globalForceSubChannel) { mutableStateOf(prefs.globalForceSubChannel) }
    var fsInviteUrl by remember(prefs.globalForceSubUrl) { mutableStateOf(prefs.globalForceSubUrl) }
    var showAddDev by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("إعدادات البوت والتطبيق", style = MaterialTheme.typography.headlineSmall)
            Text(
                "إدارة بيانات الاتصال، الاشتراك الإجباري لتفعيل البوت، والمطورين العامين",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Global Force-Subscribe Activation Channel Card (NEW)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.5.dp,
                    if (fsEnabled) ShieldEmeraldBright.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الاشتراك الإجباري لتفعيل البوت", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "لن يعمل البوت أو يُفعّل في أي مجموعة قبل اشتراك المدير أو المستخدم في هذه القناة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            label = if (fsEnabled) "مفعل" else "معطل",
                            color = if (fsEnabled) ShieldEmeraldBright else GuardAmberBright
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                fsEnabled = true
                                onSaveGlobalForceSub(true, fsChannel, fsInviteUrl)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_fs_enable_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (fsEnabled) ShieldEmeraldBright else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (fsEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تفعيل", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                fsEnabled = false
                                onSaveGlobalForceSub(false, fsChannel, fsInviteUrl)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_fs_disable_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (!fsEnabled) GuardCrimsonBright else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (!fsEnabled) GuardCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تعطيل", maxLines = 1)
                        }
                    }

                    OutlinedTextField(
                        value = fsChannel,
                        onValueChange = { fsChannel = it },
                        label = { Text("رابط أو معرف القناة (إجباري)") },
                        placeholder = { Text("@mychannel أو https://t.me/mychannel أو -100...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = fsInviteUrl,
                        onValueChange = { fsInviteUrl = it },
                        label = { Text("رابط الدعوة (اختياري للقنوات الخاصة)") },
                        placeholder = { Text("https://t.me/+abcdef...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "ملاحظة: حساب المالك الأساسي والمطورين العامين مستثنون تلقائياً من بوابة الاشتراك حتى لا يتوقف تحكمك بالبوت، بينما يُجبر باقي المستخدمين على الاشتراك أولاً قبل عرض أي معلومات.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (forceSubTestResult != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (forceSubTestResult.first) {
                                ShieldEmeraldBright.copy(alpha = 0.14f)
                            } else {
                                GuardCrimsonBright.copy(alpha = 0.14f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = forceSubTestResult.second,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (forceSubTestResult.first) ShieldEmeraldBright else GuardCrimsonBright,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onSaveGlobalForceSub(fsEnabled, fsChannel, fsInviteUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("حفظ القناة") }
                        OutlinedButton(
                            onClick = { onTestGlobalForceSub(fsChannel, fsInviteUrl) },
                            enabled = !isTestingForceSub && fsChannel.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) { Text(if (isTestingForceSub) "جاري الفحص..." else "فحص البوت") }
                    }
                }
            }
        }

        // Always-On Hosting & Battery Optimization Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.5.dp,
                    if (isIgnoringBattery) ShieldEmeraldBright.copy(alpha = 0.55f) else GuardAmberBright.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.BatteryChargingFull,
                                contentDescription = null,
                                tint = if (isIgnoringBattery) ShieldEmeraldBright else GuardAmberBright,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("الاستضافة الدائمة والبطارية", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(
                            label = if (isIgnoringBattery) "مستثنى" else "مقيد",
                            color = if (isIgnoringBattery) ShieldEmeraldBright else GuardAmberBright
                        )
                    }
                    Text(
                        text = if (isIgnoringBattery) {
                            "التطبيق مستثنى من تحسين البطارية وسيعمل البوت بالخلفية دائماً حتى عند إطفاء الشاشة أو الخروج من التطبيق، ولن يتوقف إلا عند الضغط على زر إيقاف."
                        } else {
                            "اضغط بالأسفل لاستثناء التطبيق من تحسين البطارية ومنع الهاتف من إغلاق الاستضافة الخلفية."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val direct = Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}")
                            )
                            val opened = runCatching { context.startActivity(direct) }.isSuccess
                            if (!opened) {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_battery_exempt_button")
                    ) {
                        Text(if (isIgnoringBattery) "إعدادات البطارية والاستضافة" else "استثناء من تحسين البطارية")
                    }
                }
            }
        }

        // Bot Identity Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ShieldEmeraldBright, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("هوية البوت المرتبط", style = MaterialTheme.typography.titleMedium)
                    }
                    InfoRow("الاسم", prefs.botFirstName.ifBlank { "-" })
                    InfoRow("المعرف", if (prefs.botUsername.isNotBlank()) "@${prefs.botUsername}" else "-")
                    InfoRow("آيدي البوت", prefs.botId.toString())
                    InfoRow("آيدي المالك الأساسي", prefs.ownerId.toString())
                    val maskedToken = if (prefs.botToken.length > 14) {
                        "${prefs.botToken.take(9)}••••••••${prefs.botToken.takeLast(5)}"
                    } else "غير مضبوط"
                    InfoRow("التوكن (محفوظ محلياً)", maskedToken)
                }
            }
        }

        // App Behavior Toggles
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("الوضع الليلي الداكن", style = MaterialTheme.typography.titleSmall)
                        }
                        Switch(checked = prefs.isDarkTheme, onCheckedChange = onSetDarkTheme)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("تشغيل تلقائي بعد إعادة تشغيل الهاتف", style = MaterialTheme.typography.titleSmall)
                                Text("يضمن استمرار حماية المجموعات دائماً", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = prefs.autoStartOnBoot, onCheckedChange = onSetAutoBoot)
                    }
                }
            }
        }

        // Channel Promo Button
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("رابط زر قناة التحديثات في القائمة الرئيسية (اختياري)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = channelUrl,
                        onValueChange = { channelUrl = it },
                        placeholder = { Text("https://t.me/your_channel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSetChannelUrl(channelUrl) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ الرابط") }
                }
            }
        }

        // Global Developers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("المطورون العامون (${globalDevs.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { showAddDev = true }, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة")
                }
            }
        }

        items(globalDevs, key = { it.userId }) { dev ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dev.name, style = MaterialTheme.typography.titleSmall)
                        Text("ID: ${dev.userId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onRemoveGlobalDev(dev.userId) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف المطور", tint = GuardCrimsonBright)
                    }
                }
            }
        }

        // Disconnect / Change Bot Token
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, GuardCrimsonBright.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تغيير توكن البوت أو تسجيل الخروج", style = MaterialTheme.typography.titleMedium, color = GuardCrimsonBright)
                    Text("يمكنك إيقاف البوت الحالي وإدخال توكن وآيدي جديد في أي وقت.", style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GuardCrimsonBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("فصل البوت وتغيير التوكن")
                    }
                }
            }
        }
    }

    if (showAddDev) {
        var devId by remember { mutableStateOf("") }
        var devName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDev = false },
            title = { Text("إضافة مطور عام") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = devId,
                        onValueChange = { devId = it.filter { c -> c.isDigit() } },
                        label = { Text("آيدي المطور") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = devName,
                        onValueChange = { devName = it },
                        label = { Text("الاسم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddGlobalDev(devId, devName)
                        showAddDev = false
                    },
                    enabled = devId.toLongOrNull() != null
                ) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddDev = false }) { Text("إلغاء") } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("تأكيد فصل البوت") },
            text = { Text("سيتم إيقاف البوت ومسح التوكن من الجهاز لتتمكن من إدخال توكن جديد.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetBot()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GuardCrimsonBright)
                ) { Text("نعم، افصل البوت") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoIdFamily), color = MaterialTheme.colorScheme.onSurface)
    }
}
