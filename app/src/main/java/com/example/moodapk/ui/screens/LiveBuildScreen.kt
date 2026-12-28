package com.example.moodapk.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodapk.model.BuildRecord
import com.example.moodapk.ui.LiveBuildUiState
import com.example.moodapk.ui.MoodApkViewModel
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeBg
import com.example.ui.theme.ForgeBorder
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeDanger
import com.example.ui.theme.ForgeDangerSoft
import com.example.ui.theme.ForgeEmerald
import com.example.ui.theme.ForgeEmeraldSoft
import com.example.ui.theme.ForgeMonoFamily
import com.example.ui.theme.ForgeSurface
import com.example.ui.theme.ForgeTextSecondary

@Composable
fun LiveBuildScreen(
    live: LiveBuildUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onFetchLogs: () -> Unit,
    onDownloadApk: () -> Unit,
    onSaveToDownloads: (BuildRecord) -> Unit,
    onShareApk: (BuildRecord) -> Unit,
    onOpenUrl: (String) -> Unit,
    onStartNewBuildTab: () -> Unit
) {
    val rec = live.activeRecord
    val isSuccess = rec?.status == "completed" && rec.conclusion == "success"
    val isFailed = rec?.status == "completed" && rec.conclusion == "failure" || rec?.status == "error"
    val isActive = live.isPolling || rec?.status == "uploading" || rec?.status == "queued" || rec?.status == "in_progress"

    val pulse = rememberInfiniteTransition(label = "build_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.15f else 1.0f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "build_ring"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (rec == null && live.phaseLabelAr.isBlank()) {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.HourglassTop, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(44.dp))
                        Text("لا توجد عملية بناء نشطة حالياً", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "ابدأ من تبويب «بناء» باختيار ملف ZIP لمشروعك أو تجربة أحد القوالب الجاهزة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ForgeTextSecondary
                        )
                        Button(
                            onClick = onStartNewBuildTab,
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeEmerald, contentColor = ForgeBg),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("بدء بناء جديد", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            return@LazyColumn
        }

        // Hero status card
        item {
            val accent = when {
                isSuccess -> ForgeEmerald
                isFailed -> ForgeDanger
                else -> ForgeCyan
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .scale(ringScale)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                        )
                        if (isActive && !isSuccess && !isFailed) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(40.dp),
                                strokeWidth = 3.dp,
                                color = accent
                            )
                        } else {
                            Icon(
                                imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }
                    Text(live.phaseLabelAr, style = MaterialTheme.typography.titleMedium, color = accent)
                    if (rec != null) {
                        Text("${rec.appName} • ${rec.language.badge}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${rec.repoFullName}  |  ${rec.packageName}",
                                fontFamily = ForgeMonoFamily,
                                fontSize = 11.5.sp,
                                color = ForgeTextSecondary
                            )
                        }
                    }

                    if (live.uploadTotal > 0 && rec?.status == "uploading") {
                        LinearProgressIndicator(
                            progress = { live.uploadDone.toFloat() / live.uploadTotal.coerceAtLeast(1) },
                            color = ForgeCyan,
                            trackColor = ForgeBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }

                    // Action row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRefresh,
                            border = BorderStroke(1.dp, ForgeCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_refresh_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تحديث", color = ForgeCyan)
                        }
                        if (rec?.repoUrl?.isNotBlank() == true) {
                            OutlinedButton(
                                onClick = { onOpenUrl(rec.runUrl.ifBlank { rec.repoUrl }) },
                                border = BorderStroke(1.dp, ForgeBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("GitHub", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Ready APK actions
        if (isSuccess && rec != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ForgeEmeraldSoft,
                    border = BorderStroke(1.dp, ForgeEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val hasLocal = rec.apkLocalPath.isNotBlank() && java.io.File(rec.apkLocalPath).exists()
                        Text(
                            text = if (hasLocal) "APK جاهز على جهازك (${MoodApkViewModel.formatMb(rec.apkSizeBytes)})"
                            else "اكتمل البناء! اضغط لتنزيل ملف APK إلى الهاتف",
                            style = MaterialTheme.typography.titleSmall,
                            color = ForgeEmerald
                        )
                        if (live.isDownloadingApk) {
                            LinearProgressIndicator(color = ForgeEmerald, trackColor = ForgeBorder, modifier = Modifier.fillMaxWidth())
                        }
                        if (!hasLocal) {
                            Button(
                                onClick = onDownloadApk,
                                enabled = !live.isDownloadingApk,
                                colors = ButtonDefaults.buttonColors(containerColor = ForgeEmerald, contentColor = ForgeBg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("download_apk_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("تنزيل ملف APK الآن", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onSaveToDownloads(rec) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ForgeEmerald, contentColor = ForgeBg),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("save_apk_downloads_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حفظ في التنزيلات", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onShareApk(rec) },
                                    border = BorderStroke(1.dp, ForgeEmerald),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("share_apk_button")
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, tint = ForgeEmerald, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("مشاركة APK", color = ForgeEmerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Arabic failure diagnostic card
        if (isFailed && rec != null && rec.errorSummaryAr.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ForgeDangerSoft,
                    border = BorderStroke(1.dp, ForgeDanger.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("تشخيص السبب بالعربي:", style = MaterialTheme.typography.titleSmall, color = ForgeDanger)
                        Text(rec.errorSummaryAr, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeDanger, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("إعادة محاولة البناء على GitHub", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // GitHub Actions step-by-step progress
        if (live.steps.isNotEmpty()) {
            item {
                Text("خطوات البناء على GitHub Actions:", style = MaterialTheme.typography.titleSmall, color = ForgeCyan)
            }
            items(live.steps) { step ->
                val color = when {
                    step.conclusion == "success" -> ForgeEmerald
                    step.conclusion == "failure" -> ForgeDanger
                    step.status == "in_progress" -> ForgeAmber
                    else -> ForgeTextSecondary
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ForgeSurface,
                    border = BorderStroke(0.8.dp, if (step.status == "in_progress") ForgeAmber.copy(alpha = 0.5f) else ForgeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(step.name, fontFamily = ForgeMonoFamily, fontSize = 12.sp, color = Color.White, modifier = Modifier.weight(1f))
                        }
                        Text(
                            text = when {
                                step.conclusion == "success" -> "✓"
                                step.conclusion == "failure" -> "✗"
                                step.status == "in_progress" -> "جاري..."
                                else -> "انتظار"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = color
                        )
                    }
                }
            }
        }

        // Log viewer
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, ForgeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Terminal, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(18.dp))
                            Text("سجل البناء المباشر", style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedButton(
                            onClick = onFetchLogs,
                            enabled = !live.isFetchingLog && live.primaryJobId != 0L,
                            border = BorderStroke(1.dp, ForgeBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("fetch_logs_button")
                        ) {
                            if (live.isFetchingLog) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ForgeCyan)
                            } else {
                                Text("جلب السجل", fontSize = 12.sp, color = ForgeCyan)
                            }
                        }
                    }

                    if (live.rawLogTail.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ForgeBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = live.rawLogTail,
                                    fontFamily = ForgeMonoFamily,
                                    fontSize = 10.sp,
                                    color = Color(0xFFCBD5E1),
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(10.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "اضغط «جلب السجل» أثناء أو بعد اكتمال البناء لمشاهدة مخرجات Gradle / Buildozer / Flutter كاملة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ForgeTextSecondary
                        )
                    }
                }
            }
        }
    }
}
