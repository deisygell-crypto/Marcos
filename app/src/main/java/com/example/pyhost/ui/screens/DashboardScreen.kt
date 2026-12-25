package com.example.pyhost.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.pyhost.data.AuditLogEntity
import com.example.pyhost.data.LogLevel
import com.example.pyhost.data.PyProjectEntity
import com.example.pyhost.engine.PythonRuntimeInfo
import com.example.pyhost.engine.RunningProjectMeta
import com.example.pyhost.engine.formatBytes
import com.example.pyhost.service.DeviceMetrics
import com.example.pyhost.ui.components.ClassicEmptyState
import com.example.pyhost.ui.components.LtrText
import com.example.pyhost.ui.components.RackCard
import com.example.pyhost.ui.components.ResourceGaugeRow
import com.example.pyhost.ui.components.SectionHeader
import com.example.pyhost.ui.components.StatusLedBadge
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.ServerEmeraldBright
import com.example.ui.theme.WarnAmberBright
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    projects: List<PyProjectEntity>,
    runningProjects: Map<String, RunningProjectMeta>,
    runtimeInfo: PythonRuntimeInfo,
    deviceMetrics: DeviceMetrics,
    serviceRunning: Boolean,
    auditLogs: List<AuditLogEntity>,
    onToggleService: (Boolean) -> Unit,
    onStopAll: () -> Unit,
    onQuickDeployClick: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenProjectDetail: (String) -> Unit,
    onOpenVps: () -> Unit,
    onOpenGuide: () -> Unit,
    onStopProject: (PyProjectEntity) -> Unit,
    onStartProject: (PyProjectEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_pyhost_hero)
    } else null

    val activeProjects = projects.filter { runningProjects.containsKey(it.id) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Server NOC Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.large)
            ) {
                AsyncImage(
                    model = R.drawable.img_pyhost_hero,
                    contentDescription = "خادم بايثون المحلي",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x66090C10),
                                    Color(0xCC090C10),
                                    Color(0xF20D1117)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusLedBadge(
                            label = if (activeProjects.isNotEmpty()) {
                                "${activeProjects.size} خادم نشط"
                            } else if (runtimeInfo.isInitialized) {
                                "Python ${runtimeInfo.pythonVersion} جاهز"
                            } else {
                                "جارٍ التهيئة..."
                            },
                            active = runtimeInfo.isInitialized,
                            isError = runtimeInfo.initError != null
                        )
                        StatusLedBadge(
                            label = if (serviceRunning) "الخدمة الخلفية: نشطة" else "الخلفية: متوقفة",
                            active = serviceRunning,
                            isWarning = !serviceRunning
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "لوحة استضافة PyHost VPS",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "استضافة بايثون محلية مجانية 100% على الهاتف + إدارة سيرفرات VPS عبر SSH و SFTP",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD0D7DE),
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onQuickDeployClick,
                                modifier = Modifier.testTag("dashboard_quick_deploy_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("رفع وتشغيل .py / .zip")
                            }
                            if (activeProjects.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onStopAll,
                                    modifier = Modifier.testTag("dashboard_stop_all_btn"),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF7B72)),
                                    border = BorderStroke(1.dp, Color(0x88F85149)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("إيقاف الكل")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onOpenProjects,
                                    modifier = Modifier.testTag("dashboard_create_project_btn"),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("المشاريع")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Stat KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = "الأقسام",
                    value = "${projects.size} / ${com.example.pyhost.data.HostingLimits.MAX_ISOLATED_SLOTS}",
                    sub = "${activeProjects.size} يعمل معزولاً",
                    accent = ServerEmeraldBright,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "المحرك",
                    value = runtimeInfo.pythonVersion,
                    sub = "${runtimeInfo.packages.size} حزمة",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "البطارية",
                    value = "${deviceMetrics.batteryPercent}%",
                    sub = if (deviceMetrics.isCharging) "يشحن • ${deviceMetrics.batteryTempC}°C" else "${deviceMetrics.batteryTempC}°C",
                    accent = WarnAmberBright,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Honest Architecture Clarity Banner
        item {
            RackCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "تشغيل حقيقي بدون محاكاة",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "هذا التطبيق يشغّل كود Python 3.11 فعلياً على هاتفك مجاناً 100% مع خدمة خلفية دائمة. ولإبقاء البوت أو الخادم يعمل 24/7 عند إطفاء الهاتف، اربط أي سيرفر VPS مجاني (مثل Oracle Free Tier) من قسم «السيرفرات».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onOpenGuide,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("dashboard_open_guide_btn")
                        ) {
                            Text("اقرأ دليل الاستضافة المجانية الكامل")
                        }
                    }
                }
            }
        }

        // Real Hardware Telemetry Rack
        item {
            SectionHeader(
                title = "موارد الجهاز المضيف (مباشر)",
                icon = Icons.Outlined.Memory,
                subtitle = "${deviceMetrics.deviceModel} • ${deviceMetrics.androidVersion}"
            )
        }

        item {
            RackCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ResourceGaugeRow(
                        label = "الذاكرة العشوائية (RAM)",
                        valueText = "${formatBytes(deviceMetrics.ramUsedBytes)} / ${formatBytes(deviceMetrics.ramTotalBytes)}",
                        fraction = deviceMetrics.ramFraction,
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                    ResourceGaugeRow(
                        label = "التخزين الداخلي للمشاريع والملفات",
                        valueText = "${formatBytes(deviceMetrics.storageUsedBytes)} / ${formatBytes(deviceMetrics.storageTotalBytes)}",
                        fraction = deviceMetrics.storageFraction,
                        accentColor = ServerEmeraldBright
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("عنوان الشبكة المحلية", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LtrText(
                                text = deviceMetrics.localIpAddress,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("المعالج والمعمارية", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LtrText(
                                text = "${deviceMetrics.cpuCores} Cores • ${deviceMetrics.primaryAbi}",
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Persistent Background Hosting Controls
        item {
            RackCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (serviceRunning) ServerEmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text("الخدمة الخلفية الدائمة (Foreground)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "تحافظ على عمل ملفات بايثون عند إغلاق الشاشة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = serviceRunning,
                        onCheckedChange = onToggleService,
                        modifier = Modifier.testTag("dashboard_service_switch")
                    )
                }

                if (!deviceMetrics.ignoringBatteryOptimizations && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("battery_opt_btn")
                    ) {
                        Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("استثناء التطبيق من تحسين البطارية (موصى به)")
                    }
                }
            }
        }

        // Projects Quick Control List
        item {
            SectionHeader(
                title = "المشاريع المستضافة (${projects.size})",
                icon = Icons.Outlined.Terminal,
                trailing = {
                    TextButton(onClick = onOpenProjects) {
                        Text("عرض الكل")
                    }
                }
            )
        }

        if (projects.isEmpty()) {
            item {
                ClassicEmptyState(
                    icon = Icons.Outlined.FolderOpen,
                    title = "لا توجد مشاريع بايثون بعد",
                    description = "أنشئ مشروعاً جديداً أو اختر قالباً جاهزاً (مثل خادم ويب HTTP أو عامل SQLite) وارفع ملفاتك بأي حجم.",
                    action = {
                        Button(onClick = onOpenProjects, modifier = Modifier.testTag("empty_create_project_btn")) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إنشاء أول مشروع")
                        }
                    }
                )
            }
        } else {
            items(projects.take(4), key = { it.id }) { proj ->
                val isRunning = runningProjects.containsKey(proj.id)
                RackCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = proj.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusLedBadge(
                                    label = if (isRunning) "يعمل" else if (proj.status == "ERROR") "خطأ" else "متوقف",
                                    active = isRunning,
                                    isError = !isRunning && proj.status == "ERROR"
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                LtrText(
                                    text = proj.displaySectionId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                LtrText(
                                    text = proj.entryFile,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onOpenProjectDetail(proj.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("فتح")
                            }
                            if (isRunning) {
                                Button(
                                    onClick = { onStopProject(proj) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CriticalCrimson),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Stop, contentDescription = "إيقاف", modifier = Modifier.size(16.dp))
                                }
                            } else {
                                Button(
                                    onClick = { onStartProject(proj) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = "تشغيل", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Real System Audit Logs
        item {
            SectionHeader(
                title = "سجل الأحداث الأخيرة",
                icon = Icons.Outlined.History
            )
        }

        if (auditLogs.isEmpty()) {
            item {
                RackCard {
                    Text(
                        text = "سيظهر هنا سجل حقيقي لجميع عمليات التشغيل والإيقاف والرفع واتصالات SSH.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            item {
                val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
                RackCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        auditLogs.take(8).forEachIndexed { idx, log ->
                            val color = when (runCatching { LogLevel.valueOf(log.level) }.getOrDefault(LogLevel.INFO)) {
                                LogLevel.SUCCESS -> ServerEmeraldBright
                                LogLevel.WARN -> WarnAmberBright
                                LogLevel.ERROR -> CriticalCrimson
                                LogLevel.INFO -> MaterialTheme.colorScheme.primary
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                LtrText(
                                    text = fmt.format(Date(log.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color
                                )
                                Text(
                                    text = "[${log.source}] ${log.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < minOf(auditLogs.size, 8) - 1) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            LtrText(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
