package com.example.pyhost.ui.components

import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.pyhost.data.ProjectSection
import com.example.pyhost.data.PythonVersions
import com.example.pyhost.engine.formatBytes
import com.example.ui.theme.ServerEmeraldBright

data class QuickDeployPendingFile(
    val uri: Uri,
    val fileName: String,
    val sizeBytes: Long
)

@Composable
fun QuickDeployDialog(
    pending: QuickDeployPendingFile,
    nextSlotNumber: Int?,
    onDismiss: () -> Unit,
    onConfirmDeploy: (
        projectName: String,
        sectionName: String,
        pythonVersion: String,
        autoInstallRequirements: Boolean,
        autoStart: Boolean
    ) -> Unit
) {
    val defaultName = remember(pending.fileName) {
        pending.fileName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifEmpty { "استضافة بايثون" }
    }
    var projectName by remember(defaultName) { mutableStateOf(defaultName) }
    var selectedSection by remember {
        mutableStateOf(
            when {
                pending.fileName.contains("bot", ignoreCase = true) -> ProjectSection.BOTS.name
                pending.fileName.contains("web", ignoreCase = true) ||
                    pending.fileName.contains("flask", ignoreCase = true) ||
                    pending.fileName.contains("app", ignoreCase = true) -> ProjectSection.WEB.name
                else -> ProjectSection.GENERAL.name
            }
        )
    }
    var selectedPyVer by remember { mutableStateOf(PythonVersions.LOCAL_EMBEDDED) }
    var autoReq by remember { mutableStateOf(pending.fileName.endsWith(".zip", ignoreCase = true)) }
    var autoStart by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Outlined.RocketLaunch, contentDescription = null, tint = ServerEmeraldBright)
        },
        title = { Text("نشر في قسم معزول جديد فوراً") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RackCard(borderColor = ServerEmeraldBright.copy(alpha = 0.55f)) {
                    Text(
                        text = if (nextSlotNumber != null) {
                            "سيُعزل تلقائياً في: ${com.example.pyhost.data.HostingLimits.formatSectionLabel(nextSlotNumber)} (${com.example.pyhost.data.HostingLimits.formatSectionId(nextSlotNumber)})"
                        } else {
                            "تحذير: اكتملت الأقسام المعزولة (${com.example.pyhost.data.HostingLimits.MAX_ISOLATED_SLOTS}/${com.example.pyhost.data.HostingLimits.MAX_ISOLATED_SLOTS})"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (nextSlotNumber != null) ServerEmeraldBright else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "مجلد خاص، قاعدة بيانات SQLite مستقلة، ملفات .env ومكاتب .pyhost_pkgs وخيوط معزولة تماماً عن باقي المشاريع.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                RackCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            LtrText(
                                text = pending.fileName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            Text(
                                text = if (pending.fileName.endsWith(".zip", ignoreCase = true)) {
                                    "أرشيف مشروع ZIP • ${formatBytes(pending.sizeBytes)} • يُفك ويُشغّل تلقائياً"
                                } else {
                                    "ملف Python مباشر • ${formatBytes(pending.sizeBytes)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("اسم القسم / المشروع المعزول") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_deploy_name_input")
                )

                Text("تصنيف الاستضافة:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProjectSection.entries.forEach { sec ->
                        FilterChip(
                            selected = selectedSection == sec.name,
                            onClick = { selectedSection = sec.name },
                            label = { Text(sec.labelAr) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Text("إصدار Python المطلوب:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PythonVersions.VPS_SUPPORTED.forEach { ver ->
                        FilterChip(
                            selected = selectedPyVer == ver,
                            onClick = { selectedPyVer = ver },
                            label = {
                                LtrText(if (ver == PythonVersions.LOCAL_EMBEDDED) "$ver (مدمج محلياً)" else "$ver (VPS)")
                            },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (pending.fileName.endsWith(".zip", ignoreCase = true)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تثبيت requirements.txt تلقائياً", style = MaterialTheme.typography.titleSmall)
                            Text("يُثبّت الحزم داخل هذا المشروع فقط بدون تداخل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = autoReq, onCheckedChange = { autoReq = it })
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تشغيل الاستضافة فور الرفع", style = MaterialTheme.typography.titleSmall)
                        Text("يكتشف ملف البدء والمنفذ ويشغّل الخدمة بالخلفية", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoStart, onCheckedChange = { autoStart = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmDeploy(projectName, selectedSection, selectedPyVer, autoReq, autoStart)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                modifier = Modifier.testTag("quick_deploy_confirm_btn")
            ) {
                Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("نشر وتشغيل الآن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
