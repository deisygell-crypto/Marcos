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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoubleArrow
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.netpulse.data.BreakpointRuleEntity
import com.example.netpulse.data.RewriteRuleEntity
import com.example.netpulse.engine.InterceptDecision
import com.example.netpulse.engine.InterceptStage
import com.example.netpulse.engine.PendingIntercept
import com.example.netpulse.ui.components.EmptyStateCard
import com.example.netpulse.ui.components.LtrText
import com.example.netpulse.ui.components.MethodBadge
import com.example.netpulse.ui.components.SectionHeader
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCrimson
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseEmerald

@Composable
fun InterceptScreen(
    pending: List<PendingIntercept>,
    rewriteRules: List<RewriteRuleEntity>,
    breakpointRules: List<BreakpointRuleEntity>,
    breakpointsMasterEnabled: Boolean,
    rewriteMasterEnabled: Boolean,
    sslBypassHosts: String,
    onToggleBreakpointsMaster: (Boolean) -> Unit,
    onToggleRewriteMaster: (Boolean) -> Unit,
    onResolveIntercept: (Long, InterceptDecision) -> Unit,
    onForwardAll: () -> Unit,
    onDropAll: () -> Unit,
    onSaveRewriteRule: (RewriteRuleEntity) -> Unit,
    onToggleRewriteRule: (Long, Boolean) -> Unit,
    onDeleteRewriteRule: (Long) -> Unit,
    onSaveBreakpointRule: (BreakpointRuleEntity) -> Unit,
    onToggleBreakpointRule: (Long, Boolean) -> Unit,
    onDeleteBreakpointRule: (Long) -> Unit,
    onSaveBypassHosts: (String) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    var showAddRewrite by remember { mutableStateOf(false) }
    var showAddBreakpoint by remember { mutableStateOf(false) }
    var bypassDraft by remember(sslBypassHosts) { mutableStateOf(sslBypassHosts) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PrimaryTabRow(
            selectedTabIndex = subTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                text = { Text("الطابور (${pending.size})") }
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                text = { Text("إعادة الكتابة (${rewriteRules.size})") }
            )
            Tab(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                text = { Text("قواعد التوقف (${breakpointRules.size})") }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subTab) {
                // Live Queue
                0 -> {
                    if (pending.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onForwardAll,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = PulseEmerald)
                                ) {
                                    Icon(Icons.Outlined.DoubleArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تمرير الكل")
                                }
                                OutlinedButton(
                                    onClick = onDropAll,
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, PulseCrimson)
                                ) {
                                    Icon(Icons.Outlined.Block, contentDescription = null, tint = PulseCrimson, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("إسقاط الكل", color = PulseCrimson)
                                }
                            }
                        }
                        items(pending, key = { it.id }) { item ->
                            PendingInterceptCard(item = item, onResolve = { onResolveIntercept(item.id, it) })
                        }
                    } else {
                        item {
                            EmptyStateCard(
                                title = "طابور الاعتراض فارغ",
                                description = "فعّل قاعدة في «قواعد التوقف» لإيقاف الطلب أو الرد مؤقتاً وتعديل ترويساته ومحتواه وحالة الاستجابة قبل تمريره.",
                                icon = Icons.Outlined.PauseCircleOutline,
                                action = {
                                    OutlinedButton(onClick = { subTab = 2 }) {
                                        Text("إدارة قواعد التوقف")
                                    }
                                }
                            )
                        }
                    }
                }

                // Rewrite / Mock Rules
                1 -> {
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
                                    Text("تفعيل محرك إعادة الكتابة والـ Mock", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "يعدّل الترويسات/المحتوى أو يعيد استجابة وهمية لحظياً لاختبار التطبيقات",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = rewriteMasterEnabled, onCheckedChange = onToggleRewriteMaster)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { showAddRewrite = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_rewrite_rule_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة قاعدة إعادة كتابة أو Mock")
                        }
                    }
                    if (rewriteRules.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "لا توجد قواعد إعادة كتابة",
                                description = "أضف قاعدة لحقن Header، أو استبدال نص في الطلب/الرد، أو إرجاع استجابة Mock مخصصة لاختبار الواجهات.",
                                icon = Icons.Outlined.EditNote
                            )
                        }
                    } else {
                        items(rewriteRules, key = { it.id }) { rule ->
                            RewriteRuleCard(
                                rule = rule,
                                onToggle = { onToggleRewriteRule(rule.id, it) },
                                onDelete = { onDeleteRewriteRule(rule.id) }
                            )
                        }
                    }
                }

                // Breakpoint Rules & Bypass Hosts
                2 -> {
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
                                    Text("تفعيل نقاط التوقف (Breakpoints)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "إيقاف الاتصالات المطابقة مؤقتاً لتحريرها يدوياً",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = breakpointsMasterEnabled, onCheckedChange = onToggleBreakpointsMaster)
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { showAddBreakpoint = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_breakpoint_rule_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة قاعدة توقف جديدة")
                        }
                    }
                    items(breakpointRules, key = { it.id }) { rule ->
                        BreakpointRuleCard(
                            rule = rule,
                            onToggle = { onToggleBreakpointRule(rule.id, it) },
                            onDelete = { onDeleteBreakpointRule(rule.id) }
                        )
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        SectionHeader(
                            title = "استثناءات فك تشفير SSL",
                            subtitle = "تُمرّر هذه النطاقات كنفق TLS مباشر دون فك التشفير",
                            icon = Icons.Outlined.Security
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = bypassDraft,
                                        onValueChange = { bypassDraft = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2,
                                        placeholder = { Text("example.com, bank.org") },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                                Button(
                                    onClick = { onSaveBypassHosts(bypassDraft) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("حفظ قائمة الاستثناءات")
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showAddRewrite) {
        AddRewriteRuleDialog(
            onDismiss = { showAddRewrite = false },
            onSave = {
                onSaveRewriteRule(it)
                showAddRewrite = false
            }
        )
    }
    if (showAddBreakpoint) {
        AddBreakpointRuleDialog(
            onDismiss = { showAddBreakpoint = false },
            onSave = {
                onSaveBreakpointRule(it)
                showAddBreakpoint = false
            }
        )
    }
}

@Composable
private fun PendingInterceptCard(
    item: PendingIntercept,
    onResolve: (InterceptDecision) -> Unit
) {
    var headers by remember(item.id) { mutableStateOf(item.headers) }
    var body by remember(item.id) { mutableStateOf(item.body) }
    var statusText by remember(item.id) { mutableStateOf(if (item.statusCode > 0) item.statusCode.toString() else "200") }
    val isReq = item.stage == InterceptStage.REQUEST

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, if (isReq) PulseAmber else PulseCyan)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = (if (isReq) PulseAmber else PulseCyan).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (isReq) "طلب معلّق" else "رد معلّق",
                        color = if (isReq) PulseAmber else PulseCyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                MethodBadge(item.method)
                Text(item.ruleName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LtrText(text = item.url, mono = true, fontSizeSp = 12f, maxLines = 2)

            if (!isReq) {
                OutlinedTextField(
                    value = statusText,
                    onValueChange = { statusText = it.filter(Char::isDigit).take(3) },
                    label = { Text("كود الحالة (Status Code)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = headers,
                    onValueChange = { headers = it },
                    label = { Text("Headers") },
                    minLines = 3,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily, fontSize = 11.5.sp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Body") },
                    minLines = 3,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily, fontSize = 11.5.sp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onResolve(
                            InterceptDecision(
                                forward = true,
                                modifiedUrlOrPath = item.url,
                                modifiedHeaders = headers,
                                modifiedBody = body,
                                modifiedStatusCode = statusText.toIntOrNull() ?: item.statusCode.coerceAtLeast(200)
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PulseEmerald)
                ) {
                    Text("تمرير المعدّل", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onResolve(InterceptDecision(forward = false)) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, PulseCrimson)
                ) {
                    Text("إسقاط", color = PulseCrimson, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RewriteRuleCard(
    rule: RewriteRuleEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val typeLabel = when (rule.ruleType) {
        "ADD_REQ_HEADER" -> "تعديل ترويسة الطلب"
        "ADD_RES_HEADER" -> "تعديل ترويسة الرد"
        "REPLACE_REQ_BODY" -> "استبدال في جسم الطلب"
        "REPLACE_RES_BODY" -> "استبدال في جسم الرد"
        "MOCK_RESPONSE" -> "استجابة Mock (${rule.mockStatusCode})"
        else -> rule.ruleType
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(rule.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LtrText(text = rule.matchPattern, mono = true, fontSizeSp = 11.5f, color = PulseCyan)
                Text(
                    text = "$typeLabel • نُفّذت ${rule.hitCount} مرة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = rule.isEnabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun BreakpointRuleCard(
    rule: BreakpointRuleEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(rule.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                LtrText(text = rule.matchPattern, mono = true, fontSizeSp = 11.5f, color = PulseAmber)
                val scope = buildList {
                    if (rule.interceptRequest) add("الطلب")
                    if (rule.interceptResponse) add("الرد")
                }.joinToString(" + ")
                Text(
                    text = "إيقاف: $scope • ${rule.hitCount} إصابة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = rule.isEnabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun AddRewriteRuleDialog(
    onDismiss: () -> Unit,
    onSave: (RewriteRuleEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("httpbin.org") }
    var type by remember { mutableStateOf("ADD_REQ_HEADER") }
    var targetKey by remember { mutableStateOf("X-Debug-Client") }
    var replacement by remember { mutableStateOf("NetPulse/1.0") }
    var statusCode by remember { mutableStateOf("200") }

    val types = listOf(
        "ADD_REQ_HEADER" to "Header طلب",
        "ADD_RES_HEADER" to "Header رد",
        "REPLACE_REQ_BODY" to "استبدال طلب",
        "REPLACE_RES_BODY" to "استبدال رد",
        "MOCK_RESPONSE" to "Mock رد"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("قاعدة إعادة كتابة / Mock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم القاعدة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = { pattern = it },
                        label = { Text("Match URL / Host") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    types.take(3).forEach { (k, lbl) ->
                        FilterChip(selected = type == k, onClick = { type = k }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    types.drop(3).forEach { (k, lbl) ->
                        FilterChip(selected = type == k, onClick = { type = k }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }
                if (type != "MOCK_RESPONSE") {
                    OutlinedTextField(
                        value = targetKey,
                        onValueChange = { targetKey = it },
                        label = { Text(if (type.contains("HEADER")) "اسم الترويسة (Header Name)" else "النص المراد استبداله") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = statusCode,
                        onValueChange = { statusCode = it.filter(Char::isDigit).take(3) },
                        label = { Text("كود الحالة (Status Code)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = replacement,
                    onValueChange = { replacement = it },
                    label = { Text(if (type == "MOCK_RESPONSE") "محتوى رد الـ Mock (JSON)" else "القيمة الجديدة") },
                    minLines = if (type == "MOCK_RESPONSE") 3 else 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pattern.isNotBlank()) {
                        onSave(
                            RewriteRuleEntity(
                                name = name.ifBlank { "قاعدة $pattern" },
                                matchPattern = pattern.trim(),
                                ruleType = type,
                                targetKey = targetKey.trim(),
                                replacementValue = replacement,
                                mockStatusCode = statusCode.toIntOrNull() ?: 200
                            )
                        )
                    }
                }
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun AddBreakpointRuleDialog(
    onDismiss: () -> Unit,
    onSave: (BreakpointRuleEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("httpbin.org") }
    var onReq by remember { mutableStateOf(true) }
    var onRes by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة نقطة توقف (Breakpoint)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("الاسم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = { pattern = it },
                        label = { Text("Host / URL contains") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = onReq, onCheckedChange = { onReq = it })
                    Text("إيقاف الطلب (Request)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = onRes, onCheckedChange = { onRes = it })
                    Text("إيقاف الرد (Response)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pattern.isNotBlank() && (onReq || onRes)) {
                        onSave(
                            BreakpointRuleEntity(
                                name = name.ifBlank { "توقف: $pattern" },
                                matchPattern = pattern.trim(),
                                interceptRequest = onReq,
                                interceptResponse = onRes
                            )
                        )
                    }
                }
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
