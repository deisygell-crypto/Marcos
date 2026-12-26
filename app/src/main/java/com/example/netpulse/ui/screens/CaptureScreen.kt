package com.example.netpulse.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Http
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.netpulse.data.CapturedFlowEntity
import com.example.netpulse.proxy.ProxyTelemetry
import com.example.netpulse.ui.CaptureFilters
import com.example.netpulse.ui.components.EmptyStateCard
import com.example.netpulse.ui.components.LtrText
import com.example.netpulse.ui.components.MethodBadge
import com.example.netpulse.ui.components.MetricPill
import com.example.netpulse.ui.components.StatusBadge
import com.example.netpulse.ui.components.TlsModeChip
import com.example.netpulse.ui.components.copyToClipboard
import com.example.netpulse.ui.components.formatBytes
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCrimson
import com.example.ui.theme.PulseCyan
import com.example.ui.theme.PulseEmerald
import com.example.ui.theme.PulseViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CaptureScreen(
    telemetry: ProxyTelemetry,
    isVpnActive: Boolean,
    pendingInterceptCount: Int,
    flows: List<CapturedFlowEntity>,
    totalFlowsInSession: Int,
    filters: CaptureFilters,
    isRunningSelfTest: Boolean,
    activeSessionName: String,
    filterAllApps: Boolean,
    selectedAppCount: Int,
    onStartVpn: () -> Unit,
    onStartLanProxy: () -> Unit,
    onStopAll: () -> Unit,
    onRunSelfTest: () -> Unit,
    onUpdateFilters: ((CaptureFilters) -> CaptureFilters) -> Unit,
    onResetFilters: () -> Unit,
    onOpenFlow: (Long) -> Unit,
    onToggleBookmark: (CapturedFlowEntity) -> Unit,
    onClearSession: () -> Unit,
    onExportHar: () -> Unit,
    onJumpToIntercept: () -> Unit,
    onCopied: (String) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Console Card
        item {
            val activeColor by animateColorAsState(
                targetValue = if (telemetry.isRunning) PulseEmerald else PulseAmber,
                label = "capture_state_color"
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (telemetry.isRunning) PulseEmerald.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outline
                ),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    activeColor.copy(alpha = 0.14f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_netpulse_foreground_1798279815548),
                            contentDescription = "شعار NetPulse",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(activeColor)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (telemetry.isRunning) "يعمل الآن • ${telemetry.modeLabel}" else "متوقف — جاهز للالتقاط",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "$activeSessionName • " + if (filterAllApps) "جميع التطبيقات" else "$selectedAppCount تطبيقات محددة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onExportHar,
                            modifier = Modifier.testTag("capture_export_har_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "تصدير HAR",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onClearSession,
                            modifier = Modifier.testTag("capture_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "مسح الجلسة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Endpoint address pill
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                val endpoint = "${telemetry.localIp}:${telemetry.port}"
                                copyToClipboard(context, "Proxy", endpoint)
                                onCopied("تم نسخ عنوان البروكسي: $endpoint")
                            },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Lan,
                                    contentDescription = null,
                                    tint = PulseCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "عنوان البروكسي:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(6.dp))
                                LtrText(
                                    text = "${telemetry.localIp}:${telemetry.port}",
                                    mono = true,
                                    fontWeight = FontWeight.Bold,
                                    color = PulseCyan
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "نسخ عنوان البروكسي",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (!telemetry.lastError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "تنبيه: ${telemetry.lastError}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PulseCrimson
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Primary Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!telemetry.isRunning) {
                            Button(
                                onClick = onStartVpn,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("start_vpn_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PulseAmber)
                            ) {
                                Icon(Icons.Outlined.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("تشغيل VPN", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onStartLanProxy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("start_proxy_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PulseCyan.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = PulseCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("بروكسي LAN", color = PulseCyan, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onStopAll,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stop_capture_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PulseCrimson)
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isVpnActive) "إيقاف VPN والبروكسي" else "إيقاف البروكسي", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Live End-to-End Self-Test Button
                    OutlinedButton(
                        onClick = onRunSelfTest,
                        enabled = !isRunningSelfTest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_self_test_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PulseEmerald.copy(alpha = 0.5f))
                    ) {
                        if (isRunningSelfTest) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = PulseEmerald
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جاري إرسال طلبات اختبار حقيقية عبر البروكسي...", color = PulseEmerald)
                        } else {
                            Icon(Icons.Outlined.Science, contentDescription = null, tint = PulseEmerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اختبار الالتقاط الحقيقي (HTTP + HTTPS مفكوك)", color = PulseEmerald, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (telemetry.isRunning && !isVpnActive) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "وضع LAN نشط: اضبط وكيل الواي فاي يدوياً على العنوان أعلاه، أو استخدم وضع «VPN» للتوجيه التلقائي بدون إعدادات واي فاي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PulseAmber
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Telemetry Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill("السجل", totalFlowsInSession.toString(), PulseCyan, Modifier.weight(1f))
                        MetricPill("مفكوك", telemetry.decryptedHttpsCount.toString(), PulseEmerald, Modifier.weight(1f))
                        MetricPill("أنفاق", telemetry.tunnelCount.toString(), PulseViolet, Modifier.weight(1f))
                        MetricPill("نشط", telemetry.activeConnections.toString(), PulseAmber, Modifier.weight(1f))
                    }
                }
            }
        }

        // Pending Breakpoint Alert Banner
        if (pendingInterceptCount > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onJumpToIntercept),
                    color = PulseAmber.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PulseAmber.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "⏸ يوجد $pendingInterceptCount طلب/رد معلّق في طابور الاعتراض",
                            style = MaterialTheme.typography.titleSmall,
                            color = PulseAmber
                        )
                        Text(
                            text = "عرض",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Search & Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = filters.query,
                    onValueChange = { q -> onUpdateFilters { it.copy(query = q) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("capture_search_input"),
                    placeholder = { Text("ابحث بالرابط، النطاق، المسار، أو كود الحالة...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filters.query.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilters { it.copy(query = "") } }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val methods = listOf("ALL" to "الكل", "GET" to "GET", "POST" to "POST", "PUT" to "PUT", "DELETE" to "DELETE", "CONNECT" to "TLS", "DNS" to "DNS")
                    methods.forEach { (key, label) ->
                        FilterChip(
                            selected = filters.method == key,
                            onClick = { onUpdateFilters { it.copy(method = key) } },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                    FilterChip(
                        selected = filters.onlyDecrypted,
                        onClick = { onUpdateFilters { it.copy(onlyDecrypted = !it.onlyDecrypted) } },
                        label = { Text("مفكوك فقط") }
                    )
                    FilterChip(
                        selected = filters.onlyBookmarked,
                        onClick = { onUpdateFilters { it.copy(onlyBookmarked = !it.onlyBookmarked) } },
                        label = { Text("المفضّلة") }
                    )
                    listOf("2XX", "3XX", "4XX", "5XX").forEach { sg ->
                        FilterChip(
                            selected = filters.statusGroup == sg,
                            onClick = {
                                onUpdateFilters { it.copy(statusGroup = if (it.statusGroup == sg) "ALL" else sg) }
                            },
                            label = { Text(sg) }
                        )
                    }
                    if (filters != CaptureFilters()) {
                        IconButton(onClick = onResetFilters) {
                            Icon(Icons.Outlined.FilterAltOff, contentDescription = "إعادة ضبط الفلاتر")
                        }
                    }
                }
            }
        }

        // Flow List or Empty State
        if (flows.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (totalFlowsInSession == 0) "لا توجد طلبات ملتقطة بعد" else "لا توجد نتائج مطابقة للفلاتر",
                    description = if (totalFlowsInSession == 0) {
                        "اضغط «تشغيل VPN» أو «بروكسي LAN» ثم تصفّح أو وجّه التطبيقات للبروكسي. كما يمكنك تجربة «اختبار الالتقاط الحقيقي» مباشرة."
                    } else {
                        "جرّب مسح البحث أو إعادة ضبط فلاتر الحالة وطريقة الطلب."
                    },
                    icon = Icons.Outlined.Http
                )
            }
        } else {
            items(flows, key = { it.id }) { flow ->
                FlowCard(
                    flow = flow,
                    onClick = { onOpenFlow(flow.id) },
                    onToggleBookmark = { onToggleBookmark(flow) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun FlowCard(
    flow: CapturedFlowEntity,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val timeText = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(flow.timestampMs))
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("flow_card_${flow.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MethodBadge(flow.method)
                Spacer(Modifier.width(6.dp))
                StatusBadge(flow.statusCode)
                Spacer(Modifier.width(6.dp))
                TlsModeChip(flow.tlsMode)
                Spacer(Modifier.weight(1f))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = timeText,
                        fontFamily = MonoCodeFamily,
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (flow.isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (flow.isBookmarked) "إزالة من المفضلة" else "حفظ في المفضلة",
                        tint = if (flow.isBookmarked) PulseAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            LtrText(
                text = flow.host.ifBlank { "localhost" },
                mono = true,
                fontWeight = FontWeight.Bold,
                fontSizeSp = 13f,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = 10.dp)
            )
            LtrText(
                text = if (flow.query.isNotBlank()) "${flow.path}?${flow.query}" else flow.path,
                mono = true,
                fontSizeSp = 11.5f,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(end = 10.dp, top = 2.dp)
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LtrText(text = "${flow.durationMs} ms", mono = true, fontSizeSp = 10.5f, color = PulseCyan)
                LtrText(text = "↓ ${formatBytes(flow.responseSize)}", mono = true, fontSizeSp = 10.5f, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LtrText(text = "↑ ${formatBytes(flow.requestSize)}", mono = true, fontSizeSp = 10.5f, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (flow.statusMessage.isNotBlank() && flow.statusCode == 0) {
                    Text(
                        text = flow.statusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (flow.tlsMode == "ERROR") PulseCrimson else PulseAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if ((flow.tlsMode == "SNI_ONLY" || flow.tlsMode == "ERROR") && flow.notes.isNotBlank()) {
                LtrText(
                    text = flow.notes,
                    mono = true,
                    fontSizeSp = 10f,
                    maxLines = 2,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp, top = 4.dp)
                )
            }
        }
    }
}
