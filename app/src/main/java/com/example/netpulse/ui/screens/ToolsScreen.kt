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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.netpulse.data.SessionEntity
import com.example.netpulse.engine.DevToolsEngine
import com.example.netpulse.ui.AppEntry
import com.example.netpulse.ui.components.CodeBox
import com.example.netpulse.ui.components.LtrText
import com.example.netpulse.ui.components.SectionHeader
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.PulseCrimson
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ToolsScreen(
    sessions: List<SessionEntity>,
    activeSessionId: Long,
    installedApps: List<AppEntry>,
    appsLoading: Boolean,
    filterAllApps: Boolean,
    selectedAppPackages: Set<String>,
    onCreateSession: (String) -> Unit,
    onSwitchSession: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onExportHar: () -> Unit,
    onLoadApps: () -> Unit,
    onUpdateAppFilter: (Boolean, Set<String>) -> Unit,
    onCopied: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    val tabNames = listOf("المحوّل و JWT", "المقارن (Diff)", "الجلسات و HAR", "التطبيقات")

    LaunchedEffect(subTab) {
        if (subTab == 3 && installedApps.isEmpty()) {
            onLoadApps()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PrimaryScrollableTabRow(
            selectedTabIndex = subTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 8.dp
        ) {
            tabNames.forEachIndexed { idx, name ->
                Tab(
                    selected = subTab == idx,
                    onClick = { subTab = idx },
                    text = { Text(name, fontWeight = if (subTab == idx) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        when (subTab) {
            0 -> DecoderToolTab(onCopied = onCopied)
            1 -> DiffToolTab()
            2 -> SessionsHarTab(
                sessions = sessions,
                activeSessionId = activeSessionId,
                onCreateSession = onCreateSession,
                onSwitchSession = onSwitchSession,
                onDeleteSession = onDeleteSession,
                onExportHar = onExportHar
            )
            3 -> AppFilterTab(
                apps = installedApps,
                loading = appsLoading,
                filterAllApps = filterAllApps,
                selectedPackages = selectedAppPackages,
                onRefresh = onLoadApps,
                onUpdate = onUpdateAppFilter
            )
        }
    }
}

@Composable
private fun DecoderToolTab(onCopied: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("الإدخال (نص، Base64، URL، Hex، JWT، JSON)") },
                    minLines = 4,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily, fontSize = 12.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decoder_input")
                )
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(onClick = { output = DevToolsEngine.base64Encode(input) }, label = { Text("Base64 تشفير") })
                AssistChip(onClick = { output = DevToolsEngine.base64Decode(input) }, label = { Text("Base64 فك") })
                AssistChip(onClick = { output = DevToolsEngine.urlEncode(input) }, label = { Text("URL تشفير") })
                AssistChip(onClick = { output = DevToolsEngine.urlDecode(input) }, label = { Text("URL فك") })
                AssistChip(onClick = { output = DevToolsEngine.hexEncode(input) }, label = { Text("Hex تشفير") })
                AssistChip(onClick = { output = DevToolsEngine.hexDecode(input) }, label = { Text("Hex فك") })
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(onClick = { output = DevToolsEngine.prettyJson(input) }, label = { Text("تنسيق JSON") })
                AssistChip(onClick = { output = DevToolsEngine.minifyJson(input) }, label = { Text("ضغط JSON") })
                AssistChip(onClick = { output = DevToolsEngine.inspectJwt(input) }, label = { Text("فحص JWT") })
                AssistChip(onClick = { output = "MD5: ${DevToolsEngine.hash(input, "MD5")}" }, label = { Text("MD5") })
                AssistChip(onClick = { output = "SHA-1: ${DevToolsEngine.hash(input, "SHA-1")}" }, label = { Text("SHA-1") })
                AssistChip(onClick = { output = "SHA-256: ${DevToolsEngine.hash(input, "SHA-256")}" }, label = { Text("SHA-256") })
                AssistChip(onClick = { output = "SHA-512: ${DevToolsEngine.hash(input, "SHA-512")}" }, label = { Text("SHA-512") })
            }
        }
        item {
            CodeBox(title = "الناتج (Output)", content = output, onCopied = onCopied)
        }
    }
}

@Composable
private fun DiffToolTab() {
    var left by remember { mutableStateOf("") }
    var right by remember { mutableStateOf("") }
    val diffs = remember(left, right) {
        if (left.isEmpty() && right.isEmpty()) emptyList() else DevToolsEngine.diffLines(left, right)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(title = "مقارن النصوص والاستجابات", icon = Icons.Outlined.CompareArrows)
        }
        item {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = left,
                    onValueChange = { left = it },
                    label = { Text("النص الأول (A)") },
                    minLines = 3,
                    maxLines = 7,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = right,
                    onValueChange = { right = it },
                    label = { Text("النص الثاني (B)") },
                    minLines = 3,
                    maxLines = 7,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (diffs.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            diffs.forEach { (kind, line) ->
                                val bg = when (kind) {
                                    "ADD" -> PulseEmerald.copy(alpha = 0.16f)
                                    "DEL" -> PulseCrimson.copy(alpha = 0.16f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val fg = when (kind) {
                                    "ADD" -> PulseEmerald
                                    "DEL" -> PulseCrimson
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Text(
                                    text = line,
                                    color = fg,
                                    fontFamily = MonoCodeFamily,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bg, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionsHarTab(
    sessions: List<SessionEntity>,
    activeSessionId: Long,
    onCreateSession: (String) -> Unit,
    onSwitchSession: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onExportHar: () -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showCreate = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("جلسة جديدة")
                }
                OutlinedButton(
                    onClick = onExportHar,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PulseCyan)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, tint = PulseCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("تصدير HAR 1.2", color = PulseCyan)
                }
            }
        }
        items(sessions, key = { it.id }) { s ->
            val isActive = s.id == activeSessionId
            val dt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(s.createdAtMs))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSwitchSession(s.id) },
                color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isActive) "${s.name} (نشطة)" else s.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LtrText(text = dt, mono = true, fontSizeSp = 11f, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (sessions.size > 1) {
                        IconButton(onClick = { onDeleteSession(s.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الجلسة", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("إنشاء جلسة التقاط جديدة") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("اسم الجلسة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateSession(draftName.ifBlank { "جلسة ${sessions.size + 1}" })
                    draftName = ""
                    showCreate = false
                }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun AppFilterTab(
    apps: List<AppEntry>,
    loading: Boolean,
    filterAllApps: Boolean,
    selectedPackages: Set<String>,
    onRefresh: () -> Unit,
    onUpdate: (Boolean, Set<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var hideSystem by remember { mutableStateOf(true) }

    val filtered = remember(apps, query, hideSystem) {
        apps.filter {
            (!hideSystem || !it.isSystem) &&
                (query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("التقاط جميع التطبيقات", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (filterAllApps) "يعمل الآن على كل التطبيقات" else "مقيد بـ ${selectedPackages.size} تطبيقات محددة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = filterAllApps,
                        onCheckedChange = { onUpdate(it, selectedPackages) }
                    )
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث عن تطبيق...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "تحديث القائمة")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = hideSystem,
                    onClick = { hideSystem = !hideSystem },
                    label = { Text("إخفاء تطبيقات النظام") },
                    leadingIcon = { Icon(Icons.Outlined.Apps, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                if (!filterAllApps && selectedPackages.isNotEmpty()) {
                    AssistChip(
                        onClick = { onUpdate(false, emptySet()) },
                        label = { Text("مسح التحديد (${selectedPackages.size})") }
                    )
                }
            }
        }
        if (loading) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { app ->
                val checked = selectedPackages.contains(app.packageName)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val next = if (checked) selectedPackages - app.packageName else selectedPackages + app.packageName
                            onUpdate(false, next)
                        },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (checked && !filterAllApps) PulseCyan else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked && !filterAllApps,
                            onCheckedChange = {
                                val next = if (checked) selectedPackages - app.packageName else selectedPackages + app.packageName
                                onUpdate(false, next)
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            LtrText(
                                text = app.packageName,
                                mono = true,
                                fontSizeSp = 11f,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
