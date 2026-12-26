package com.example.netpulse.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.netpulse.crypto.CaInfo
import com.example.netpulse.data.NetPulsePrefs
import com.example.netpulse.ui.components.CodeBox
import com.example.netpulse.ui.components.SectionHeader
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCrimson
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseEmerald

@Composable
fun SettingsScreen(
    prefs: NetPulsePrefs,
    caInfo: CaInfo,
    onInstallCa: () -> Unit,
    onShareCa: () -> Unit,
    onRegenerateCa: () -> Unit,
    onSavePort: (Int) -> Unit,
    onToggleSslDecrypt: (Boolean) -> Unit,
    onToggleBlockQuic: (Boolean) -> Unit,
    onToggleCaptureDns: (Boolean) -> Unit,
    onToggleCaptureSni: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onClearAllFlows: () -> Unit,
    onCopied: (String) -> Unit
) {
    var portDraft by remember(prefs.proxyPort) { mutableStateOf(prefs.proxyPort.toString()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Root CA Studio
        item {
            SectionHeader(
                title = "استوديو الشهادة الجذرية (Root CA)",
                subtitle = "شهادة X.509 RSA-2048 حقيقية لفك تشفير HTTPS للتطبيقات التي تثق بها",
                icon = Icons.Outlined.VerifiedUser
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, PulseEmerald.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (caInfo.isReady) "الشهادة جاهزة ومفعّلة محلياً" else "جاري تهيئة الشهادة...",
                            style = MaterialTheme.typography.titleSmall,
                            color = PulseEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${caInfo.notBefore} → ${caInfo.notAfter}",
                                fontFamily = MonoCodeFamily,
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    CodeBox(
                        title = "بصمة SHA-256",
                        content = caInfo.sha256Fingerprint,
                        onCopied = onCopied
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onInstallCa,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("install_ca_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = PulseEmerald),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تثبيت في النظام", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onShareCa,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PulseCyan)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, tint = PulseCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("مشاركة .crt", color = PulseCyan)
                        }
                    }
                    OutlinedButton(
                        onClick = onRegenerateCa,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إعادة توليد شهادة Root CA جديدة")
                    }
                    Text(
                        text = "خطوات التثبيت: اضغط «تثبيت في النظام» واختر (شهادة CA) من إعدادات الأمان في أندرويد. بعد ذلك يمكنك فك تشفير طلبات المتصفحات وتطبيقات التطوير والتطبيقات التي تثق بشهادات المستخدم.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Proxy & Engine Settings
        item {
            SectionHeader(title = "إعدادات البروكسي والمحرك", icon = Icons.Outlined.Tune)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = portDraft,
                                onValueChange = { portDraft = it.filter(Char::isDigit).take(5) },
                                label = { Text("منفذ البروكسي (Port)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                val p = portDraft.toIntOrNull()
                                if (p != null && p in 1024..65535) onSavePort(p)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("حفظ") }
                    }

                    SettingToggleRow(
                        title = "فك تشفير HTTPS (MITM المحلي)",
                        subtitle = "توليد شهادات فورية لكل نطاق موقّعة بشهادتك الجذرية",
                        checked = prefs.sslDecryptionEnabled,
                        onCheckedChange = onToggleSslDecrypt
                    )
                    SettingToggleRow(
                        title = "إسقاط QUIC (UDP/443)",
                        subtitle = "يشجع المتصفحات على استخدام HTTP/2 TCP القابل للفحص",
                        checked = prefs.blockQuicUdp443,
                        onCheckedChange = onToggleBlockQuic
                    )
                    SettingToggleRow(
                        title = "تسجيل استعلامات DNS",
                        subtitle = "إظهار النطاقات المطلوبة عبر شبكة VPN",
                        checked = prefs.captureDnsQueries,
                        onCheckedChange = onToggleCaptureDns
                    )
                    SettingToggleRow(
                        title = "تسجيل TLS SNI",
                        subtitle = "عرض اسم الخادم عند تعذّر فك التشفير",
                        checked = prefs.captureTlsSni,
                        onCheckedChange = onToggleCaptureSni
                    )
                }
            }
        }

        // Appearance & Danger zone
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = PulseAmber)
                            Spacer(Modifier.width(8.dp))
                            Text("المظهر الداكن (Obsidian)", style = MaterialTheme.typography.titleSmall)
                        }
                        Switch(checked = prefs.darkTheme, onCheckedChange = onToggleDarkTheme)
                    }
                    OutlinedButton(
                        onClick = onClearAllFlows,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, PulseCrimson)
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = PulseCrimson)
                        Spacer(Modifier.width(6.dp))
                        Text("مسح جميع الطلبات المحفوظة", color = PulseCrimson)
                    }
                }
            }
        }

        // Honest Platform Limitations Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = PulseAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ملاحظة تقنية صريحة حول أندرويد بدون روت", style = MaterialTheme.typography.titleSmall, color = PulseAmber)
                    }
                    Text(
                        text = "• التطبيقات المبنية على Android 7+ والتي لا تثق بشهادات المستخدم (User CA) أو تستخدم SSL Pinning لا يمكن فك تشفيرها على نظام أندرويد بدون روت.\n" +
                            "• يمكنك فحص هذه الاتصالات عبر تطبيقات التطوير التي تملكها بإضافة <certificates src=\"user\"/> في network_security_config.xml، كما يسجّل NetPulse بياناتها الوصفية (النطاق والمنفذ).\n" +
                            "• لا يدعم التطبيق الروت الوهمي أو حقن Frida لأن نظام الحماية (SELinux/Sandbox) في أندرويد يمنع ذلك فعلياً دون روت حقيقي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
