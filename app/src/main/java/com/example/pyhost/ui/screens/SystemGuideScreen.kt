package com.example.pyhost.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.pyhost.data.UserPrefs
import com.example.pyhost.engine.PythonRuntimeInfo
import com.example.pyhost.ui.components.LtrText
import com.example.pyhost.ui.components.RackCard
import com.example.pyhost.ui.components.SectionHeader
import com.example.pyhost.ui.components.TerminalBox
import com.example.ui.theme.TerminalOk

@Composable
fun SystemGuideScreen(
    prefs: UserPrefs,
    runtimeInfo: PythonRuntimeInfo,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetWakeLock: (Boolean) -> Unit,
    onSetWifiLock: (Boolean) -> Unit,
    onSetAutoBoot: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetTerminalFontSize: (Int) -> Unit,
    onRefreshRuntime: () -> Unit,
    onClearAuditLogs: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var pkgSearch by remember { mutableStateOf("") }

    val filteredPkgs = remember(runtimeInfo.packages, pkgSearch) {
        if (pkgSearch.isBlank()) runtimeInfo.packages
        else runtimeInfo.packages.filter { it.name.contains(pkgSearch, ignoreCase = true) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "إعدادات النظام والدليل الواضح",
                icon = Icons.Outlined.Settings,
                subtitle = "شرح مبسّط كامل + تحكم متقدم في المحرك والطاقة والمظهر"
            )
        }

        // Settings Rack
        item {
            RackCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingSwitchRow(
                        title = "المظهر الكلاسيكي الداكن (Server NOC)",
                        subtitle = "بدّل بين الوضع الداكن الاحترافي والوضع الفاتح الواضح",
                        checked = prefs.isDarkTheme,
                        onCheckedChange = onSetDarkTheme,
                        testTag = "setting_dark_theme"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        title = "قفل المعالج (Partial WakeLock)",
                        subtitle = "يمنع الهاتف من إيقاف المعالج أثناء تشغيل ملفات بايثون في الخلفية",
                        checked = prefs.wakeLockEnabled,
                        onCheckedChange = onSetWakeLock
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        title = "قفل الشبكة (WifiLock)",
                        subtitle = "يحافظ على اتصال الواي فاي للبوتات والخوادم المحلية",
                        checked = prefs.wifiLockEnabled,
                        onCheckedChange = onSetWifiLock
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        title = "تشغيل المشاريع تلقائياً بعد إعادة تشغيل الهاتف",
                        subtitle = "يعمل مع المشاريع المفعّل فيها خيار الإقلاع التلقائي",
                        checked = prefs.autoStartOnBoot,
                        onCheckedChange = onSetAutoBoot
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        title = "إبقاء الشاشة مضاءة أثناء فتح التطبيق",
                        subtitle = "مفيد لمراقبة السجلات المباشرة والطرفية لفترات طويلة",
                        checked = prefs.keepScreenOn,
                        onCheckedChange = onSetKeepScreenOn
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("حجم خط الطرفية والمحرر", style = MaterialTheme.typography.titleSmall)
                            Text("${prefs.terminalFontSizeSp} sp", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onSetTerminalFontSize(prefs.terminalFontSizeSp - 1) }) {
                                Icon(Icons.Outlined.Remove, contentDescription = "تصغير الخط")
                            }
                            LtrText("${prefs.terminalFontSizeSp}", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { onSetTerminalFontSize(prefs.terminalFontSizeSp + 1) }) {
                                Icon(Icons.Outlined.Add, contentDescription = "تكبير الخط")
                            }
                        }
                    }
                }
            }
        }

        // System Permissions & Maintenance Shortcuts
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إعدادات البطارية")
                }
                OutlinedButton(
                    onClick = onClearAuditLogs,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مسح سجل الأحداث")
                }
            }
        }

        // Honest Step-by-Step Guide
        item {
            SectionHeader(
                title = "دليل الاستخدام والاستضافة المجانية",
                icon = Icons.Outlined.Book
            )
        }

        item {
            RackCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. عزل كامل بين المشاريع محلياً (بدون تداخل)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "• كل مشروع يحصل على قسم مستقل ومجلد خاص وبيئة متغيرات (.env) معزولة وذاكرة وحدات منفصلة (ملف config.py في مشروع لا يتداخل أبداً مع config.py في مشروع آخر).\n" +
                            "• إذا شغّلت أكثر من خادم ويب معاً، يخصص النظام منفذاً منفصلاً تلقائياً (8080، 8081، 8082...).\n" +
                            "• من تبويب «المكاتب (pip)» داخل كل مشروع يمكنك تثبيت حزم Pure-Python مستقلة داخل .pyhost_pkgs/ لهذا المشروع فقط.\n" +
                            "• المحرك المحلي يشغّل CPython 3.11 مدمجاً مع أشهر 14+ مكتبة جاهزة (requests, flask, httpx, bs4, pyTelegramBotAPI, PyYAML, schedule, dotenv...).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            val deployCmd = "python3.12 -m venv .venv && .venv/bin/pip install -r requirements.txt && nohup .venv/bin/python -u main.py > app.log 2>&1 &"
            RackCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("2. عدة إصدارات Python (3.10 / 3.11 / 3.12 / 3.13) وجميع المكاتب على VPS", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "المكاتب الضخمة التي تحتاج ترجمة C/CUDA (مثل numpy, pandas, opencv, torch, tensorflow) أو تشغيل أكثر من إصدار Python كامل جنباً إلى جنب يتطلب سيرفر Linux VPS حقيقي:\n" +
                            "• اربط سيرفرك المجاني (مثل Oracle Cloud Always Free أو Google Cloud e2-micro) من قسم «السيرفرات».\n" +
                            "• داخل طرفية SSH ستجد أزرار جاهزة لإنشاء بيئة معزولة (.venv) لكل مشروع بأي إصدار بايثون (3.10 إلى 3.13) دون أي تداخل:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TerminalBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LtrText(deployCmd, color = TerminalOk, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(deployCmd))
                                onNotify("تم نسخ الأمر")
                            }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ الأمر", tint = TerminalOk)
                            }
                        }
                    }
                }
            }
        }

        // Live Python 3.11 Runtime & Installed Packages Inspector
        item {
            SectionHeader(
                title = "حزم ومعلومات محرك Python المدمج",
                icon = Icons.Outlined.Extension,
                subtitle = "CPython ${runtimeInfo.pythonVersion} • ${runtimeInfo.machine} • ${runtimeInfo.packages.size} حزمة مثبتة",
                trailing = {
                    IconButton(onClick = onRefreshRuntime) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "تحديث المعلومات")
                    }
                }
            )
        }

        item {
            OutlinedTextField(
                value = pkgSearch,
                onValueChange = { pkgSearch = it },
                label = { Text("ابحث في حزم بايثون المثبتة") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filteredPkgs.isEmpty()) {
            item {
                RackCard {
                    Text(
                        "المكتبة القياسية لـ Python 3.11 (http.server, sqlite3, json, asyncio, threading, urllib, zipfile, ssl...) متاحة بالكامل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredPkgs, key = { it.name }) { pkg ->
                RackCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LtrText(pkg.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        LtrText("v${pkg.version}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
