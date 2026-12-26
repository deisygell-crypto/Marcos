package com.example.netpulse.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.netpulse.data.CapturedFlowEntity
import com.example.netpulse.data.RepeaterTabEntity
import com.example.netpulse.engine.DevToolsEngine
import com.example.netpulse.engine.RequestExporter
import com.example.netpulse.ui.components.CodeBox
import com.example.netpulse.ui.components.EmptyStateCard
import com.example.netpulse.ui.components.LtrText
import com.example.netpulse.ui.components.StatusBadge
import com.example.netpulse.ui.components.copyToClipboard
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCyan
import java.net.URL

@Composable
fun RepeaterScreen(
    tabs: List<RepeaterTabEntity>,
    activeTabId: Long?,
    isSending: Boolean,
    onSelectTab: (Long) -> Unit,
    onCreateTab: () -> Unit,
    onSaveTab: (RepeaterTabEntity) -> Unit,
    onDeleteTab: (Long) -> Unit,
    onExecute: (RepeaterTabEntity, Boolean) -> Unit,
    onCopied: (String) -> Unit
) {
    val context = LocalContext.current
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Saved Tabs Strip
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCreateTab,
                    modifier = Modifier.testTag("repeater_new_tab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "تبويب جديد", tint = MaterialTheme.colorScheme.primary)
                }
                tabs.forEach { tab ->
                    val selected = tab.id == activeTab?.id
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tab.id) },
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp)
                        ) {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            IconButton(onClick = { onDeleteTab(tab.id) }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "إغلاق التبويب",
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeTab == null) {
            Column(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    title = "المكرّر (Repeater) جاهز",
                    description = "أنشئ تبويباً جديداً أو أرسل أي طلب ملتقط من شاشة الالتقاط لتعديله وإعادة إرساله مباشرة.",
                    action = {
                        Button(onClick = onCreateTab, modifier = Modifier.testTag("repeater_create_first")) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إنشاء أول طلب")
                        }
                    }
                )
            }
            return@Column
        }

        var method by remember(activeTab.id) { mutableStateOf(activeTab.method) }
        var url by remember(activeTab.id) { mutableStateOf(activeTab.url) }
        var headers by remember(activeTab.id) { mutableStateOf(activeTab.headers) }
        var body by remember(activeTab.id) { mutableStateOf(activeTab.body) }
        var ignoreTls by remember { mutableStateOf(false) }
        var resSubTab by remember { mutableIntStateOf(0) }

        fun currentDraft() = activeTab.copy(
            method = method,
            url = url,
            headers = headers,
            body = body,
            title = runCatching {
                val u = URL(if (url.startsWith("http")) url else "https://$url")
                "$method ${u.host.take(14)}"
            }.getOrDefault("$method طلب")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Method Selector + Send
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD").forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(m, fontFamily = MonoCodeFamily, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                }
                            }
                        )
                    }
                }
            }

            // URL & Editors
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = url,
                                onValueChange = { url = it },
                                label = { Text("Request URL") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoCodeFamily, fontSize = 12.5.sp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("repeater_url_input")
                            )
                            OutlinedTextField(
                                value = headers,
                                onValueChange = { headers = it },
                                label = { Text("Headers (Key: Value)") },
                                minLines = 2,
                                maxLines = 6,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily, fontSize = 11.5.sp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = body,
                                onValueChange = { body = it },
                                label = { Text("Body (JSON / Form / Text)") },
                                minLines = 2,
                                maxLines = 8,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily, fontSize = 11.5.sp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "تجاهل أخطاء الشهادة (للسيرفرات المحلية فقط)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(checked = ignoreTls, onCheckedChange = { ignoreTls = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onExecute(currentDraft(), ignoreTls) },
                                enabled = !isSending,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("repeater_send_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = PulseAmber),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSending) "جاري الإرسال..." else "إرسال الطلب", fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = {
                                    onSaveTab(currentDraft())
                                    onCopied("تم حفظ الطلب")
                                }
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = "حفظ", tint = PulseCyan)
                            }
                        }

                        // Export snippet chips
                        val fakeEntity = runCatching {
                            val u = URL(if (url.startsWith("http")) url else "https://$url")
                            CapturedFlowEntity(
                                method = method,
                                scheme = u.protocol,
                                host = u.host,
                                port = if (u.port != -1) u.port else if (u.protocol == "https") 443 else 80,
                                path = u.path.ifBlank { "/" },
                                query = u.query.orEmpty(),
                                requestHeaders = headers,
                                requestBody = body
                            )
                        }.getOrNull()

                        if (fakeEntity != null) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AssistChip(onClick = {
                                    copyToClipboard(context, "cURL", RequestExporter.toCurl(fakeEntity))
                                    onCopied("تم نسخ cURL")
                                }, label = { Text("cURL") })
                                AssistChip(onClick = {
                                    copyToClipboard(context, "Python", RequestExporter.toPythonRequests(fakeEntity))
                                    onCopied("تم نسخ كود Python")
                                }, label = { Text("Python") })
                                AssistChip(onClick = {
                                    copyToClipboard(context, "Kotlin", RequestExporter.toKotlinOkHttp(fakeEntity))
                                    onCopied("تم نسخ كود Kotlin")
                                }, label = { Text("Kotlin") })
                                AssistChip(onClick = {
                                    copyToClipboard(context, "JS", RequestExporter.toJavaScriptFetch(fakeEntity))
                                    onCopied("تم نسخ كود JS")
                                }, label = { Text("JS") })
                            }
                        }
                    }
                }
            }

            // Response Panel
            if (activeTab.lastStatusCode > 0 || activeTab.lastResponseBody.isNotBlank()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("الاستجابة", style = MaterialTheme.typography.titleMedium)
                        StatusBadge(activeTab.lastStatusCode)
                        LtrText(text = "${activeTab.lastDurationMs} ms", mono = true, color = PulseCyan)
                    }
                }
                item {
                    PrimaryTabRow(
                        selectedTabIndex = resSubTab,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Tab(selected = resSubTab == 0, onClick = { resSubTab = 0 }, text = { Text("JSON منسّق") })
                        Tab(selected = resSubTab == 1, onClick = { resSubTab = 1 }, text = { Text("الترويسات") })
                        Tab(selected = resSubTab == 2, onClick = { resSubTab = 2 }, text = { Text("خام") })
                    }
                }
                item {
                    when (resSubTab) {
                        0 -> CodeBox(
                            title = "Response Body (JSON)",
                            content = DevToolsEngine.prettyJson(activeTab.lastResponseBody),
                            onCopied = onCopied,
                            wrapText = false
                        )
                        1 -> CodeBox(
                            title = "Response Headers",
                            content = activeTab.lastResponseHeaders,
                            onCopied = onCopied
                        )
                        else -> CodeBox(
                            title = "Raw Response",
                            content = activeTab.lastResponseBody,
                            onCopied = onCopied
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
