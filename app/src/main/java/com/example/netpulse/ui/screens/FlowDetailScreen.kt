package com.example.netpulse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.netpulse.data.CapturedFlowEntity
import com.example.netpulse.engine.DevToolsEngine
import com.example.netpulse.engine.RequestExporter
import com.example.netpulse.ui.components.CodeBox
import com.example.netpulse.ui.components.LtrText
import com.example.netpulse.ui.components.MethodBadge
import com.example.netpulse.ui.components.StatusBadge
import com.example.netpulse.ui.components.TlsModeChip
import com.example.netpulse.ui.components.copyToClipboard
import com.example.netpulse.ui.components.formatBytes
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowDetailScreen(
    flow: CapturedFlowEntity,
    onBack: () -> Unit,
    onSendToRepeater: (CapturedFlowEntity) -> Unit,
    onCreateMock: (CapturedFlowEntity) -> Unit,
    onToggleBookmark: (CapturedFlowEntity) -> Unit,
    onSaveNotes: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onCopied: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var noteDraft by remember(flow.id) { mutableStateOf(flow.notes) }
    val tabs = listOf("ملخص", "الطلب", "الرد", "JSON", "تصدير")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MethodBadge(flow.method)
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(flow.statusCode)
                        Spacer(Modifier.width(8.dp))
                        LtrText(
                            text = flow.host.ifBlank { "Flow #${flow.id}" },
                            mono = true,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("flow_detail_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = { onToggleBookmark(flow) }) {
                        Icon(
                            imageVector = if (flow.isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "مفضلة",
                            tint = if (flow.isBookmarked) PulseAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDelete(flow.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "حذف الطلب",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Quick Action Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { onSendToRepeater(flow) },
                    label = { Text("إرسال للمكرّر") },
                    leadingIcon = { Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("detail_send_repeater")
                )
                AssistChip(
                    onClick = { onCreateMock(flow) },
                    label = { Text("إنشاء قاعدة Mock") },
                    leadingIcon = { Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = {
                        copyToClipboard(context, "cURL", RequestExporter.toCurl(flow))
                        onCopied("تم نسخ أمر cURL")
                    },
                    label = { Text("نسخ cURL") },
                    leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = {
                        copyToClipboard(context, "URL", flow.fullUrl)
                        onCopied("تم نسخ الرابط")
                    },
                    label = { Text("نسخ الرابط") }
                )
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 8.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label, fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        item {
                            CodeBox(title = "الرابط الكامل", content = flow.fullUrl, onCopied = onCopied)
                        }
                        item {
                            val timeStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(flow.timestampMs))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MetaRow("الطريقة", flow.method)
                                    MetaRow("الحالة", "${flow.statusCode} ${flow.statusMessage}")
                                    MetaRow("البروتوكول", flow.protocol)
                                    MetaRow("وضع التشفير", flow.tlsMode) { TlsModeChip(flow.tlsMode) }
                                    MetaRow("الزمن", "${flow.durationMs} ms", accent = PulseCyan)
                                    MetaRow("حجم الطلب", formatBytes(flow.requestSize))
                                    MetaRow("حجم الرد", formatBytes(flow.responseSize))
                                    MetaRow("نوع المحتوى", flow.contentType.ifBlank { "—" })
                                    MetaRow("عنوان العميل", flow.clientIp)
                                    MetaRow("التوقيت", timeStr)
                                }
                            }
                        }
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("ملاحظات المحلل", style = MaterialTheme.typography.labelLarge)
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = noteDraft,
                                        onValueChange = { noteDraft = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2,
                                        placeholder = { Text("اكتب ملاحظاتك حول هذا الطلب...") },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = { onSaveNotes(flow.id, noteDraft) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("حفظ الملاحظة")
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            CodeBox(title = "ترويسات الطلب (Request Headers)", content = flow.requestHeaders, onCopied = onCopied)
                        }
                        item {
                            CodeBox(title = "محتوى الطلب (Request Body)", content = flow.requestBody, onCopied = onCopied)
                        }
                    }

                    2 -> {
                        item {
                            CodeBox(title = "ترويسات الرد (Response Headers)", content = flow.responseHeaders, onCopied = onCopied)
                        }
                        item {
                            CodeBox(title = "محتوى الرد (Response Body)", content = flow.responseBody, onCopied = onCopied)
                        }
                    }

                    3 -> {
                        val reqJson = DevToolsEngine.prettyJson(flow.requestBody)
                        val resJson = DevToolsEngine.prettyJson(flow.responseBody)
                        item {
                            CodeBox(title = "JSON الرد (منسّق)", content = resJson, onCopied = onCopied, wrapText = false)
                        }
                        item {
                            CodeBox(title = "JSON الطلب (منسّق)", content = reqJson, onCopied = onCopied, wrapText = false)
                        }
                    }

                    4 -> {
                        item {
                            CodeBox(title = "أمر cURL", content = RequestExporter.toCurl(flow), onCopied = onCopied)
                        }
                        item {
                            CodeBox(title = "Python (requests)", content = RequestExporter.toPythonRequests(flow), onCopied = onCopied, wrapText = false)
                        }
                        item {
                            CodeBox(title = "Kotlin (OkHttp)", content = RequestExporter.toKotlinOkHttp(flow), onCopied = onCopied, wrapText = false)
                        }
                        item {
                            CodeBox(title = "JavaScript (fetch)", content = RequestExporter.toJavaScriptFetch(flow), onCopied = onCopied, wrapText = false)
                        }
                        item {
                            CodeBox(title = "طلب HTTP الخام (Raw)", content = RequestExporter.toRawHttp(flow), onCopied = onCopied)
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun MetaRow(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color? = null,
    badge: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (badge != null) {
            badge()
        } else {
            LtrText(
                text = value,
                mono = true,
                fontWeight = FontWeight.Medium,
                color = accent ?: MaterialTheme.colorScheme.onSurface,
                fontSizeSp = 12f
            )
        }
    }
}
