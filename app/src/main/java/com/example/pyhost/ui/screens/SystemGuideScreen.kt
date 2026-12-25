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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.pyhost.data.UserPrefs
import com.example.pyhost.engine.PythonRuntimeInfo
import com.example.pyhost.engine.TelegramConnectionTestResult
import com.example.pyhost.ui.components.LtrText
import com.example.pyhost.ui.components.RackCard
import com.example.pyhost.ui.components.SectionHeader
import com.example.pyhost.ui.components.TerminalBox
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.ServerEmeraldBright
import com.example.ui.theme.TerminalOk
import com.example.ui.theme.WarnAmberBright

@Composable
fun SystemGuideScreen(
    prefs: UserPrefs,
    runtimeInfo: PythonRuntimeInfo,
    tgTestResult: TelegramConnectionTestResult?,
    isTestingTg: Boolean,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetWakeLock: (Boolean) -> Unit,
    onSetWifiLock: (Boolean) -> Unit,
    onSetAutoBoot: (Boolean) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetTerminalFontSize: (Int) -> Unit,
    onSaveNetworkBypass: (Boolean, String, String, Boolean) -> Unit,
    onTestTelegramConnection: (Boolean, String, String, Boolean) -> Unit,
    onRefreshRuntime: () -> Unit,
    onClearAuditLogs: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var pkgSearch by remember { mutableStateOf("") }

    var forceIpv4Input by remember(prefs.forceIpv4) { mutableStateOf(prefs.forceIpv4) }
    var proxyEnabledInput by remember(prefs.proxyEnabled) { mutableStateOf(prefs.proxyEnabled) }
    var proxyUrlInput by remember(prefs.proxyUrl) { mutableStateOf(prefs.proxyUrl) }
    var tgBaseInput by remember(prefs.telegramApiBaseUrl) { mutableStateOf(prefs.telegramApiBaseUrl) }

    val cfWorkerSnippet = remember {
        """
export default {
  async fetch(req) {
    const u = new URL(req.url);
    u.hostname = "api.telegram.org";
    return fetch(new Request(u, req));
  }
};
        """.trimIndent()
    }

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
                title = "تجاوز حظر تليجرام (العراق والشبكات المحجوبة)",
                icon = Icons.Outlined.Public,
                subtitle = "تُطبّق تلقائياً على جميع الأقسام الـ15 وأي بوت ترفعه دون تعديل الكود"
            )
        }

        item {
            RackCard(borderColor = WarnAmberBright.copy(alpha = 0.55f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "تنبيه مهم حول بروكسي تليجرام الداخلي (MTProto)",
                        style = MaterialTheme.typography.titleSmall,
                        color = WarnAmberBright
                    )
                    Text(
                        text = "بروكسي تليجرام داخل التطبيق (tg://proxy) يعمل فقط للمراسلة داخل تطبيق تليجرام ولا يعمل مع بوتات API. لتشغيل بوتاتك في العراق بدون مشاكل استخدم أحد الحلول التالية:\n" +
                            "1) رابط وسيط Cloudflare Worker مجاني وبدون VPN (الأفضل والأسرع).\n" +
                            "2) بروكسي HTTP أو SOCKS5 (مثل socks5h:// أو http://) — مدمج مع مكتبة PySocks.\n" +
                            "3) تشغيل VPN على الهاتف أو رفع البوت على سيرفر VPS خارجي من تبويب «السيرفرات».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        title = "إجبار الاتصال عبر IPv4",
                        subtitle = "يعالج خطأ Errno 101: Network is unreachable على شبكات الواي فاي في أندرويد",
                        checked = forceIpv4Input,
                        onCheckedChange = { forceIpv4Input = it },
                        testTag = "setting_force_ipv4"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingSwitchRow(
                        title = "تفعيل بروكسي عام لجميع البوتات (HTTP / SOCKS5)",
                        subtitle = "يُحقن تلقائياً داخل كل بوت ما لم يحدد بروكسي خاص في ملف .env",
                        checked = proxyEnabledInput,
                        onCheckedChange = { proxyEnabledInput = it },
                        testTag = "setting_proxy_enabled"
                    )
                    if (proxyEnabledInput) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = proxyUrlInput,
                                onValueChange = { proxyUrlInput = it },
                                label = { Text("Proxy URL (http:// or socks5h://)") },
                                placeholder = { Text("socks5h://127.0.0.1:1080") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setting_proxy_url")
                            )
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = tgBaseInput,
                            onValueChange = { tgBaseInput = it },
                            label = { Text("Cloudflare Worker / Telegram API Base URL") },
                            placeholder = { Text("https://tg-proxy.yourname.workers.dev") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setting_tg_api_base")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSaveNetworkBypass(
                                    proxyEnabledInput,
                                    proxyUrlInput,
                                    tgBaseInput,
                                    forceIpv4Input
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_network_bypass_btn")
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ وتطبيق")
                        }
                        OutlinedButton(
                            onClick = {
                                onTestTelegramConnection(
                                    proxyEnabledInput,
                                    proxyUrlInput,
                                    tgBaseInput,
                                    forceIpv4Input
                                )
                            },
                            enabled = !isTestingTg,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_tg_conn_btn")
                        ) {
                            if (isTestingTg) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اختبار الاتصال")
                        }
                    }
                    if (tgTestResult != null) {
                        RackCard(
                            borderColor = (if (tgTestResult.ok) ServerEmeraldBright else CriticalCrimson).copy(alpha = 0.6f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (tgTestResult.ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (tgTestResult.ok) ServerEmeraldBright else CriticalCrimson,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tgTestResult.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (tgTestResult.ok) ServerEmeraldBright else CriticalCrimson
                                )
                            }
                        }
                    }
                    Text(
                        text = "كود وسيط Cloudflare Worker المجاني (أنشئ Worker على dash.cloudflare.com والصق هذا الكود ثم ضع رابطه بالأعلى):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TerminalBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LtrText(
                                text = cfWorkerSnippet,
                                color = TerminalOk,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(cfWorkerSnippet))
                                onNotify("تم نسخ كود Cloudflare Worker")
                            }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ كود Worker", tint = TerminalOk)
                            }
                        }
                    }
                }
            }
        }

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
