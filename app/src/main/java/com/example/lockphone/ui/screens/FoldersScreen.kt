package com.example.lockphone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.lockphone.data.ProtectedFolder
import com.example.lockphone.data.VaultFormatters
import com.example.ui.theme.VaultAmber
import com.example.ui.theme.VaultAmberSoft
import com.example.ui.theme.VaultBg
import com.example.ui.theme.VaultBorder
import com.example.ui.theme.VaultCard
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanSoft
import com.example.ui.theme.VaultDanger
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultEmeraldSoft
import com.example.ui.theme.VaultTextMuted
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary

@Composable
fun FoldersScreen(
    folders: List<ProtectedFolder>,
    isBusy: Boolean,
    isScanning: Boolean,
    onAddFolder: () -> Unit,
    onRefresh: () -> Unit,
    onEncryptFolder: (ProtectedFolder) -> Unit,
    onDecryptFolder: (ProtectedFolder) -> Unit,
    onRemoveFolder: (ProtectedFolder) -> Unit
) {
    var pendingRemove by remember { mutableStateOf<ProtectedFolder?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAddFolder,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VaultEmerald, contentColor = VaultBg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("folders_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة مجلد للحماية")
                }

                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isScanning && !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VaultBorder),
                    modifier = Modifier.testTag("folders_refresh_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VaultEmerald)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "تحديث", modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("فحص")
                }
            }
        }

        if (folders.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = VaultCard),
                    border = BorderStroke(1.dp, VaultBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = VaultTextMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Text("لا توجد مجلدات مرتبطة بعد", style = MaterialTheme.typography.titleMedium, color = VaultTextPrimary)
                        Text(
                            text = "اضغط «إضافة مجلد للحماية» واختر المجلدات التي تريد تشفيرها بضغطة زر (مثل Documents أو Pictures أو أي مجلد خاص بك). يعمل بدون أذونات تخزين شاملة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextSecondary
                        )
                    }
                }
            }
        } else {
            items(folders, key = { it.uriString }) { folder ->
                FolderCard(
                    folder = folder,
                    isBusy = isBusy,
                    onEncrypt = { onEncryptFolder(folder) },
                    onDecrypt = { onDecryptFolder(folder) },
                    onRequestRemove = { pendingRemove = folder }
                )
            }
        }
    }

    pendingRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            containerColor = VaultCard,
            title = {
                Text("إزالة «${target.displayName}» من القائمة؟", color = VaultTextPrimary)
            },
            text = {
                Text(
                    text = if (target.encryptedCount > 0) {
                        "تنبيه: هذا المجلد يحتوي على ${target.encryptedCount} ملف مشفّر حالياً. لن تُحذف الملفات، لكن يجب إعادة إضافته أو فك تشفيره لاحقاً بنفس كلمة السر."
                    } else {
                        "سيتم إزالة المجلد من قائمة التطبيق فقط، ولن يُحذف أي ملف من هاتفك."
                    },
                    color = VaultTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveFolder(target)
                        pendingRemove = null
                    }
                ) {
                    Text("إزالة", color = VaultDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) {
                    Text("إلغاء", color = VaultTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun FolderCard(
    folder: ProtectedFolder,
    isBusy: Boolean,
    onEncrypt: () -> Unit,
    onDecrypt: () -> Unit,
    onRequestRemove: () -> Unit
) {
    val badgeBg = when {
        !folder.isAccessible -> VaultAmberSoft
        folder.isFullyEncrypted -> VaultEmeraldSoft
        folder.isFullyUnlocked -> VaultCyanSoft
        else -> VaultAmberSoft
    }
    val badgeColor = when {
        !folder.isAccessible -> VaultAmber
        folder.isFullyEncrypted -> VaultEmeraldBright
        folder.isFullyUnlocked -> VaultCyan
        else -> VaultAmber
    }
    val badgeText = when {
        !folder.isAccessible -> "صلاحية مفقودة"
        folder.totalFiles == 0 -> "فارغ"
        folder.isFullyEncrypted -> "مشفّر بالكامل"
        folder.isFullyUnlocked -> "مفتوح"
        else -> "جزئي"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VaultCard),
        border = BorderStroke(1.dp, if (folder.isFullyEncrypted) VaultEmerald.copy(alpha = 0.5f) else VaultBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                !folder.isAccessible -> Icons.Filled.Warning
                                folder.isFullyEncrypted -> Icons.Filled.Lock
                                else -> Icons.Filled.FolderOpen
                            },
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = VaultTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${folder.encryptedCount} مشفّر • ${folder.plainCount} مفتوح • ${VaultFormatters.formatSize(folder.totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VaultTextSecondary
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onRequestRemove, enabled = !isBusy) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "إزالة المجلد", tint = VaultDanger)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEncrypt,
                    enabled = !isBusy && folder.isAccessible && folder.plainCount > 0,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VaultEmerald, contentColor = VaultBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تشفير (${folder.plainCount})")
                }
                OutlinedButton(
                    onClick = onDecrypt,
                    enabled = !isBusy && folder.isAccessible && folder.encryptedCount > 0,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VaultCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VaultCyan),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فك (${folder.encryptedCount})")
                }
            }
        }
    }
}
