package com.example.lockphone.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.lockphone.data.OperationProgress
import com.example.lockphone.data.ProtectedFolder
import com.example.lockphone.data.VaultFormatters
import com.example.lockphone.data.VaultLogEntry
import com.example.ui.theme.MonoFont
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultAmberSoft
import com.example.ui.theme.VaultBg
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultCard
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanSoft
import com.example.ui.theme.VaultElevated
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultEmeraldSoft
import com.example.ui.theme.VaultTextMuted
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary

@Composable
fun DashboardScreen(
    folders: List<ProtectedFolder>,
    latestLog: VaultLogEntry?,
    progress: OperationProgress,
    isScanning: Boolean,
    onAddFolder: () -> Unit,
    onRefresh: () -> Unit,
    onEncryptAll: () -> Unit,
    onDecryptAll: () -> Unit,
    onCancelOp: () -> Unit,
    onOpenFoldersTab: () -> Unit,
    onLockAppNow: () -> Unit
) {
    val totalFiles = folders.sumOf { it.totalFiles }
    val encryptedCount = folders.sumOf { it.encryptedCount }
    val plainCount = folders.sumOf { it.plainCount }
    val totalBytes = folders.sumOf { it.totalBytes }

    val statusLabel = when {
        folders.isEmpty() -> "أضف مجلداتك للبدء"
        totalFiles == 0 -> "المجلدات فارغة حالياً"
        plainCount == 0 && encryptedCount > 0 -> "محمي ومشفّر بالكامل"
        encryptedCount == 0 && plainCount > 0 -> "مفتوح وجاهز للعمل"
        else -> "حماية جزئية ($encryptedCount مشفّر / $plainCount مفتوح)"
    }
    val statusColor = when {
        folders.isEmpty() || totalFiles == 0 -> VaultTextSecondary
        plainCount == 0 && encryptedCount > 0 -> VaultEmeraldBright
        encryptedCount == 0 && plainCount > 0 -> VaultCyan
        else -> VaultAmber
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Vault Status Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0A2A27), VaultCard, Color(0xFF0B1F3A))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_lock_phone_fg),
                            contentDescription = "حالة الخزنة",
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = statusColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "AES-256-GCM • بدون إنترنت • لا حذف قبل التحقق",
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultTextSecondary
                            )
                        }
                        IconButton(onClick = onLockAppNow, modifier = Modifier.testTag("quick_lock_app_button")) {
                            Icon(Icons.Filled.Lock, contentDescription = "قفل التطبيق فوراً", tint = VaultAmber)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatTile(label = "المجلدات", value = "${folders.size}", color = VaultTextPrimary, modifier = Modifier.weight(1f))
                        StatTile(label = "مشفّر", value = "$encryptedCount", color = VaultEmeraldBright, modifier = Modifier.weight(1f))
                        StatTile(label = "مفتوح", value = "$plainCount", color = VaultCyan, modifier = Modifier.weight(1f))
                        StatTile(label = "الحجم", value = VaultFormatters.formatSize(totalBytes), color = VaultAmber, modifier = Modifier.weight(1.2f))
                    }
                }
            }
        }

        // Live Operation Progress
        AnimatedVisibility(visible = progress.isRunning) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = if (progress.isEncrypting) VaultEmeraldSoft else VaultCyanSoft),
                border = BorderStroke(1.2.dp, if (progress.isEncrypting) VaultEmerald else VaultCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (progress.isEncrypting) {
                                "جاري تشفير جميع الملفات..."
                            } else {
                                "جاري فك تشفير جميع الملفات..."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (progress.isEncrypting) VaultEmeraldBright else VaultCyan
                        )
                        IconButton(onClick = onCancelOp, modifier = Modifier.testTag("cancel_op_button")) {
                            Icon(Icons.Filled.Close, contentDescription = "إيقاف آمن", tint = VaultTextPrimary)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress.fraction },
                        color = if (progress.isEncrypting) VaultEmeraldBright else VaultCyan,
                        trackColor = VaultBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${progress.processedFiles}/${progress.totalFiles} ملف • ${VaultFormatters.formatSpeed(progress.processedBytes, progress.elapsedMs)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFont),
                            color = VaultTextPrimary
                        )
                        Text(
                            text = "${(progress.fraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = VaultTextPrimary
                        )
                    }
                    Text(
                        text = progress.currentFileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Giant One-Tap Encrypt ALL & Decrypt ALL buttons
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = VaultCard),
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("التحكم الفوري بضغطة زر", style = MaterialTheme.typography.titleSmall, color = VaultTextPrimary)
                    IconButton(onClick = onRefresh, enabled = !isScanning && !progress.isRunning) {
                        if (isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VaultEmerald)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "تحديث الإحصائيات", tint = VaultTextSecondary)
                        }
                    }
                }

                Button(
                    onClick = onEncryptAll,
                    enabled = !progress.isRunning && folders.isNotEmpty(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultEmerald,
                        contentColor = VaultBg
                    ),
                    contentPadding = PaddingValues(vertical = 18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("encrypt_all_button")
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (plainCount > 0) "تشفير جميع الملفات الآن ($plainCount)" else "تشفير جميع الملفات (قفل)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "سريع وبالتوازي — بدون حذف أي ملف غير مكتمل",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedButton(
                    onClick = onDecryptAll,
                    enabled = !progress.isRunning && folders.isNotEmpty(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, VaultCyan),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = VaultCyanSoft,
                        contentColor = VaultCyan
                    ),
                    contentPadding = PaddingValues(vertical = 18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decrypt_all_button")
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (encryptedCount > 0) "فك تشفير جميع الملفات ($encryptedCount)" else "فك تشفير جميع الملفات (فتح)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "يستعيد الأسماء والصيغ الأصلية بدقة كاملة",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextSecondary
                        )
                    }
                }
            }
        }

        // Quick Add Folder CTA / Summary
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = VaultCard),
            border = BorderStroke(1.dp, VaultBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("المجلدات المرتبطة (${folders.size})", style = MaterialTheme.typography.titleSmall, color = VaultTextPrimary)
                    if (folders.isNotEmpty()) {
                        TextButton(onClick = onOpenFoldersTab) {
                            Text("إدارة الكل", color = VaultCyan)
                        }
                    }
                }

                if (folders.isEmpty()) {
                    Text(
                        text = "اختر مجلداتك المهمة مرة واحدة فقط (مثل المستندات، الصور، الفيديوهات، أو التنزيلات) وبعدها ستتمكن من تشفيرها أو فتحها كلها بضغطة زر.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                } else {
                    folders.take(3).forEach { folder ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VaultElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    tint = if (folder.isFullyEncrypted) VaultEmeraldBright else VaultAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.displayName, style = MaterialTheme.typography.labelLarge, color = VaultTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${folder.encryptedCount} مشفّر • ${folder.plainCount} مفتوح • ${VaultFormatters.formatSize(folder.totalBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onAddFolder,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VaultEmerald.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VaultEmeraldBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_add_folder_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة مجلد لحمايته")
                }
            }
        }

        // Latest Operation Summary
        if (latestLog != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = VaultCard,
                border = BorderStroke(1.dp, VaultBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (latestLog.isEncryptAction) VaultEmeraldSoft else VaultCyanSoft,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (latestLog.isEncryptAction) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = if (latestLog.isEncryptAction) VaultEmeraldBright else VaultCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "آخر عملية: ${latestLog.titleAr}",
                            style = MaterialTheme.typography.labelLarge,
                            color = VaultTextPrimary
                        )
                        Text(
                            text = "${latestLog.successCount} ملف • ${VaultFormatters.formatDuration(latestLog.durationMs)} • ${VaultFormatters.formatSpeed(latestLog.processedBytes, latestLog.durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextSecondary
                        )
                    }
                }
            }
        }

        // Honest Android Safety Note
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = VaultAmberSoft.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, VaultAmber.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VaultAmber, modifier = Modifier.size(18.dp))
                Text(
                    text = "يحمي التطبيق جميع المجلدات التي تضيفها بتشفير حقيقي AES-256-GCM، ولا يحذف أي ملف أصلي إلا بعد التأكد من اكتمال وسلامة نسخته البديلة. (نظام أندرويد نفسه يشفّر بيانات التطبيقات الأخرى تلقائياً عند قفل الشاشة.)",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VaultBg.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, VaultBorder.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFont),
                color = color,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VaultTextMuted,
                maxLines = 1
            )
        }
    }
}
