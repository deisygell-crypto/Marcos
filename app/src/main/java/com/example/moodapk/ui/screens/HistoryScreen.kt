package com.example.moodapk.ui.screens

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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodapk.model.BuildRecord
import com.example.moodapk.ui.MoodApkViewModel
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeBg
import com.example.ui.theme.ForgeBorder
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeDanger
import com.example.ui.theme.ForgeEmerald
import com.example.ui.theme.ForgeEmeraldSoft
import com.example.ui.theme.ForgeMonoFamily
import com.example.ui.theme.ForgeSurface
import com.example.ui.theme.ForgeTextSecondary
import java.io.File

@Composable
fun HistoryScreen(
    records: List<BuildRecord>,
    onMonitor: (BuildRecord) -> Unit,
    onSaveToDownloads: (BuildRecord) -> Unit,
    onShareApk: (BuildRecord) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDelete: (BuildRecord) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (records.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ForgeSurface,
                    border = BorderStroke(1.dp, ForgeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Android, contentDescription = null, tint = ForgeEmerald, modifier = Modifier.size(44.dp))
                        Text("لا توجد تطبيقات مبنية بعد", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "ستظهر هنا كل المشاريع التي تبنيها عبر GitHub مع ملفات الـ APK الجاهزة للحفظ أو المشاركة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ForgeTextSecondary
                        )
                    }
                }
            }
            return@LazyColumn
        }

        items(records, key = { it.id }) { rec ->
            val hasApk = rec.apkLocalPath.isNotBlank() && File(rec.apkLocalPath).exists()
            val statusColor = when {
                rec.status == "completed" && rec.conclusion == "success" -> ForgeEmerald
                rec.status == "completed" && rec.conclusion == "failure" || rec.status == "error" -> ForgeDanger
                else -> ForgeAmber
            }
            val statusText = when {
                rec.status == "completed" && rec.conclusion == "success" -> "ناجح"
                rec.status == "completed" && rec.conclusion == "failure" -> "فشل"
                rec.status == "error" -> "خطأ"
                else -> "جاري / انتظار"
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, if (hasApk) ForgeEmerald.copy(alpha = 0.4f) else ForgeBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_card_${rec.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(rec.appName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (hasApk) ForgeEmeraldSoft else ForgeBg
                                ) {
                                    Text(
                                        text = "${rec.language.badge} • $statusText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = rec.packageName + (if (hasApk) " • ${MoodApkViewModel.formatMb(rec.apkSizeBytes)}" else ""),
                                    fontFamily = ForgeMonoFamily,
                                    fontSize = 11.sp,
                                    color = ForgeCyan
                                )
                                Text(
                                    text = rec.repoFullName,
                                    fontFamily = ForgeMonoFamily,
                                    fontSize = 10.5.sp,
                                    color = ForgeTextSecondary
                                )
                            }
                        }
                        IconButton(onClick = { onDelete(rec) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف ${rec.appName}", tint = ForgeDanger)
                        }
                    }

                    if (rec.errorSummaryAr.isNotBlank() && statusColor == ForgeDanger) {
                        Text(rec.errorSummaryAr, style = MaterialTheme.typography.bodySmall, color = ForgeDanger)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (hasApk) {
                            Button(
                                onClick = { onSaveToDownloads(rec) },
                                colors = ButtonDefaults.buttonColors(containerColor = ForgeEmerald, contentColor = ForgeBg),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("حفظ بالتنزيلات", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onShareApk(rec) },
                                border = BorderStroke(1.dp, ForgeEmerald.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, tint = ForgeEmerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("مشاركة", color = ForgeEmerald, fontSize = 12.sp)
                            }
                        } else {
                            Button(
                                onClick = { onMonitor(rec) },
                                colors = ButtonDefaults.buttonColors(containerColor = ForgeCyan, contentColor = ForgeBg),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("متابعة البناء", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onOpenUrl(rec.repoUrl) },
                                border = BorderStroke(1.dp, ForgeBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("المستودع", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
