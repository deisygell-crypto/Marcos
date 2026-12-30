package com.example.lockphone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.lockphone.data.VaultFormatters
import com.example.lockphone.data.VaultLogEntry
import com.example.lockphone.data.VaultSettings
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultBg
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultCard
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultDanger
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultTextMuted
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary

@Composable
fun SettingsScreen(
    settings: VaultSettings,
    totalEncryptedCount: Int,
    onToggleAutoLock: (Boolean) -> Unit,
    onToggleHideNames: (Boolean) -> Unit,
    onChangePassword: (String, String, String, () -> Unit) -> Unit,
    onLockNow: () -> Unit,
    onClearLogs: () -> Unit
) {
    var showChangePwdDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("إعدادات الأمان والتشفير", style = MaterialTheme.typography.titleSmall, color = VaultTextPrimary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("قفل تلقائي عند مغادرة التطبيق", style = MaterialTheme.typography.labelLarge, color = VaultTextPrimary)
                            Text("يمسح مفتاح التشفير من الذاكرة فوراً عند الخروج", style = MaterialTheme.typography.bodySmall, color = VaultTextSecondary)
                        }
                        Switch(
                            checked = settings.autoLockOnBackground,
                            onCheckedChange = onToggleAutoLock,
                            colors = SwitchDefaults.colors(checkedThumbColor = VaultBg, checkedTrackColor = VaultEmerald),
                            modifier = Modifier.testTag("toggle_auto_lock")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إخفاء أسماء الملفات عند التشفير", style = MaterialTheme.typography.labelLarge, color = VaultTextPrimary)
                            Text("يستبدل الاسم الأصلي برمز عشوائي ويعيده تلقائياً عند فك التشفير", style = MaterialTheme.typography.bodySmall, color = VaultTextSecondary)
                        }
                        Switch(
                            checked = settings.hideFileNames,
                            onCheckedChange = onToggleHideNames,
                            colors = SwitchDefaults.colors(checkedThumbColor = VaultBg, checkedTrackColor = VaultCyan),
                            modifier = Modifier.testTag("toggle_hide_names")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showChangePwdDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VaultAmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VaultAmber),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_change_password_button")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تغيير كلمة السر")
                        }

                        Button(
                            onClick = onLockNow,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VaultDanger, contentColor = VaultTextPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lock_now_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("قفل التطبيق الآن")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = VaultCard),
                border = BorderStroke(1.dp, VaultEmerald.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = VaultEmeraldBright, modifier = Modifier.size(22.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("مواصفات الحماية الحقيقية", style = MaterialTheme.typography.titleSmall, color = VaultTextPrimary)
                        Text("• خوارزمية: AES-256-GCM مع التحقق لكل مقطع (256 KB)", style = MaterialTheme.typography.bodySmall, color = VaultTextSecondary)
                        Text("• اشتقاق المفتاح: PBKDF2-HMAC-SHA256 (${settings.iterations} دورة)", style = MaterialTheme.typography.bodySmall, color = VaultTextSecondary)
                        Text("• الخصوصية: بدون إذن إنترنت وبدون إرسال أي بيانات للخارج", style = MaterialTheme.typography.bodySmall, color = VaultTextSecondary)
                        Text("• التوافق: Android 7.0 (API 24) وحتى أحدث إصدار", style = MaterialTheme.typography.bodySmall, color = VaultTextSecondary)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = VaultCyan, modifier = Modifier.size(20.dp))
                    Text("سجل العمليات (${settings.logs.size})", style = MaterialTheme.typography.titleSmall, color = VaultTextPrimary)
                }
                if (settings.logs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = VaultTextMuted)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مسح السجل", color = VaultTextMuted)
                    }
                }
            }
        }

        if (settings.logs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VaultCard,
                    border = BorderStroke(1.dp, VaultBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "لا توجد عمليات تشفير أو فك تشفير مسجّلة بعد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextMuted,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(settings.logs, key = { it.id }) { log ->
                LogEntryRow(log)
            }
        }
    }

    if (showChangePwdDialog) {
        ChangePasswordDialog(
            totalEncryptedCount = totalEncryptedCount,
            onDismiss = { showChangePwdDialog = false },
            onConfirm = { cur, next, confirm ->
                onChangePassword(cur, next, confirm) { showChangePwdDialog = false }
            }
        )
    }
}

@Composable
private fun LogEntryRow(log: VaultLogEntry) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VaultCard,
        border = BorderStroke(1.dp, VaultBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (log.isEncryptAction) Icons.Filled.Lock else Icons.Filled.LockOpen,
                contentDescription = null,
                tint = if (log.isEncryptAction) VaultEmeraldBright else VaultCyan,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(log.titleAr, style = MaterialTheme.typography.labelLarge, color = VaultTextPrimary)
                Text(
                    text = "نجح ${log.successCount} • تخطي ${log.skippedCount} • فشل ${log.failedCount} • ${VaultFormatters.formatDuration(log.durationMs)} (${VaultFormatters.formatSpeed(log.processedBytes, log.durationMs)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
                if (log.noteAr.isNotBlank()) {
                    Text(log.noteAr, style = MaterialTheme.typography.bodySmall, color = VaultAmber)
                }
            }
            Text(
                text = VaultFormatters.formatTimestamp(log.timestampMs),
                style = MaterialTheme.typography.labelSmall,
                color = VaultTextMuted
            )
        }
    }
}

@Composable
private fun ChangePasswordDialog(
    totalEncryptedCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VaultCard,
        title = { Text("تغيير كلمة السر", color = VaultTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (totalEncryptedCount > 0) {
                    Text(
                        text = "يجب فك تشفير جميع الملفات ($totalEncryptedCount ملف مشفّر) أولاً قبل تغيير كلمة السر حتى تبقى جميع ملفاتك قابلة للفتح بأمان.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultAmber
                    )
                } else {
                    OutlinedTextField(
                        value = current,
                        onValueChange = { current = it },
                        label = { Text("كلمة السر الحالية") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = next,
                        onValueChange = { next = it },
                        label = { Text("كلمة السر الجديدة") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it },
                        label = { Text("تأكيد كلمة السر الجديدة") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (totalEncryptedCount == 0) {
                TextButton(onClick = { onConfirm(current, next, confirm) }) {
                    Text("حفظ", color = VaultEmeraldBright)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (totalEncryptedCount > 0) "حسناً" else "إلغاء", color = VaultTextSecondary)
            }
        }
    )
}
