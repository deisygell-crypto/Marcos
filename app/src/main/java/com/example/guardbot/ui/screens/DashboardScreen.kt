package com.example.guardbot.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.guardbot.data.BotPreferences
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.telegram.EngineStatus
import com.example.guardbot.telegram.EngineTelemetry
import com.example.guardbot.ui.components.AddGroupDialog
import com.example.guardbot.ui.components.BroadcastDialog
import com.example.guardbot.ui.components.EmptyStateCard
import com.example.guardbot.ui.components.SectionHeader
import com.example.guardbot.ui.components.StatBentoCard
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.GuardAmberBright
import com.example.ui.theme.GuardCrimsonBright
import com.example.ui.theme.MonoIdFamily
import com.example.ui.theme.ShieldEmeraldBright
import com.example.ui.theme.TelegramCyanBright

@Composable
fun DashboardScreen(
    prefs: BotPreferences,
    telemetry: EngineTelemetry,
    groups: List<GroupConfigEntity>,
    onToggleBot: () -> Unit,
    onAddGroup: (String) -> Unit,
    onBroadcast: (String) -> Unit,
    onOpenGroup: (Long) -> Unit,
    onOpenGroupsTab: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFactory: () -> Unit = {},
    onOpenCommands: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    var isIgnoringBattery by remember {
        mutableStateOf(powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true)
    }

    DisposableEffect(lifecycleOwner, powerManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isIgnoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }

    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_bot_profile) else null
    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_bot_profile) else null

    val totalBlocked = remember(groups) { groups.sumOf { it.totalBlockedActions } }
    val totalMessages = remember(groups) { groups.sumOf { it.totalMessagesProcessed } }
    val activeGroupsCount = remember(groups) { groups.count { it.isActivated } }

    val statusColor = when (telemetry.status) {
        EngineStatus.RUNNING -> ShieldEmeraldBright
        EngineStatus.CONNECTING, EngineStatus.RECONNECTING -> GuardAmberBright
        EngineStatus.ERROR -> GuardCrimsonBright
        EngineStatus.STOPPED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Live Engine Status Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_bot_profile,
                    contentDescription = "صورة البوت الرئيسية",
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF070C14).copy(alpha = 0.35f),
                                    Color(0xFF070C14).copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(label = telemetry.status.labelAr, color = statusColor)
                        if (telemetry.lastPingMs > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.45f)
                            ) {
                                Text(
                                    text = "\u2066${telemetry.lastPingMs} ms\u2069",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoIdFamily),
                                    color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_bot_profile,
                            contentDescription = "أيقونة البوت",
                            placeholder = previewHero,
                            error = previewHero,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prefs.botFirstName.ifBlank { "درع تلجرام" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (prefs.botUsername.isNotBlank()) "\u2066@${prefs.botUsername}\u2069  •  عزل تام لكل مجموعة" else "جاهز للتشغيل",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoIdFamily),
                                color = TelegramCyanBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!telemetry.lastError.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = (if (telemetry.status == EngineStatus.RECONNECTING) GuardAmberBright else GuardCrimsonBright).copy(alpha = 0.18f),
                            border = BorderStroke(
                                1.dp,
                                (if (telemetry.status == EngineStatus.RECONNECTING) GuardAmberBright else GuardCrimsonBright).copy(alpha = 0.45f)
                            )
                        ) {
                            Text(
                                text = telemetry.lastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (telemetry.status == EngineStatus.RECONNECTING) GuardAmberBright else GuardCrimsonBright,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        val isActive = telemetry.status == EngineStatus.RUNNING ||
                            telemetry.status == EngineStatus.CONNECTING ||
                            telemetry.status == EngineStatus.RECONNECTING
                        Button(
                            onClick = onToggleBot,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_toggle_bot_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isActive) GuardCrimsonBright else MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Icon(
                                imageVector = if (isActive) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isActive) "إيقاف البوت" else "تشغيل البوت الآن")
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickActionPill(
                        label = "إضافة جروب",
                        icon = Icons.Filled.AddCircleOutline,
                        tint = TelegramCyanBright,
                        onClick = { showAddDialog = true },
                        testTag = "quick_add_group"
                    )
                }
                item {
                    QuickActionPill(
                        label = "أضف البوت لجروب",
                        icon = Icons.Filled.Groups,
                        tint = ShieldEmeraldBright,
                        onClick = {
                            if (prefs.botUsername.isNotBlank()) {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://t.me/${prefs.botUsername}?startgroup=true")
                                )
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        testTag = "quick_invite_group"
                    )
                }
                item {
                    QuickActionPill(
                        label = "إذاعة عامة",
                        icon = Icons.Filled.Campaign,
                        tint = GuardAmberBright,
                        onClick = { showBroadcastDialog = true },
                        testTag = "quick_broadcast"
                    )
                }
                item {
                    QuickActionPill(
                        label = "مصنع البوتات",
                        icon = Icons.Filled.Factory,
                        tint = ShieldEmeraldBright,
                        onClick = onOpenFactory,
                        testTag = "quick_open_factory"
                    )
                }
                item {
                    QuickActionPill(
                        label = "دليل الأوامر",
                        icon = Icons.Filled.MenuBook,
                        tint = TelegramCyanBright,
                        onClick = onOpenCommands,
                        testTag = "quick_open_commands"
                    )
                }
            }
        }

        // Strict Security Policy Status Strip (Clickable to open Settings)
        item {
            Surface(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (prefs.globalForceSubEnabled && prefs.globalForceSubChannel.isNotBlank()) {
                        ShieldEmeraldBright.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_forcesub_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "نظام الأمان المعزول والاشتراك الإجباري",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "اضغط لإدارة قناة التفعيل الإجبارية • كل مجموعة مستقلة 100%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        label = if (prefs.globalForceSubEnabled && prefs.globalForceSubChannel.isNotBlank()) {
                            "اشتراك إجباري مفعل"
                        } else {
                            "ضبط القناة"
                        },
                        color = if (prefs.globalForceSubEnabled && prefs.globalForceSubChannel.isNotBlank()) {
                            ShieldEmeraldBright
                        } else {
                            GuardAmberBright
                        },
                        showDot = true
                    )
                }
            }
        }

        // 24/7 Hosting & Battery Optimization Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isIgnoringBattery) ShieldEmeraldBright.copy(alpha = 0.4f) else GuardAmberBright.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.BatteryChargingFull,
                                contentDescription = null,
                                tint = if (isIgnoringBattery) ShieldEmeraldBright else GuardAmberBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("استضافة خلفية دائمة 24/7", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (isIgnoringBattery) {
                                        "مستثنى من البطارية — يستمر البوت بالعمل حتى عند إطفاء الشاشة"
                                    } else {
                                        "اسمح بالتشغيل الدائم لمنع النظام من إيقاف البوت عند إطفاء الشاشة"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        StatusPill(
                            label = if (isIgnoringBattery) "مستمر" else "مطلوب إذن",
                            color = if (isIgnoringBattery) ShieldEmeraldBright else GuardAmberBright,
                            showDot = true
                        )
                    }
                    if (!isIgnoringBattery) {
                        OutlinedButton(
                            onClick = {
                                val direct = Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                                val opened = runCatching { context.startActivity(direct) }.isSuccess
                                if (!opened) {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dashboard_battery_exempt_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("تفعيل الاستثناء من تحسين البطارية")
                        }
                    }
                }
            }
        }

        // 2x2 Bento KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBentoCard(
                        title = "المجموعات والقنوات",
                        value = "${groups.size}",
                        subtitle = "$activeGroupsCount مفعلة",
                        icon = Icons.Filled.Groups,
                        accent = TelegramCyanBright,
                        modifier = Modifier.weight(1f)
                    )
                    StatBentoCard(
                        title = "المخالفات الممنوعة",
                        value = "$totalBlocked",
                        subtitle = "حماية فورية",
                        icon = Icons.Filled.Shield,
                        accent = ShieldEmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBentoCard(
                        title = "الرسائل المفحوصة",
                        value = "$totalMessages",
                        icon = Icons.Filled.Forum,
                        accent = GuardAmberBright,
                        modifier = Modifier.weight(1f)
                    )
                    StatBentoCard(
                        title = "التحديثات المستلمة",
                        value = "${telemetry.updatesReceived}",
                        icon = Icons.Filled.Speed,
                        accent = Color(0xFFA78BFA),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Welcome Banner Preview Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ShieldEmeraldBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("صورة البوت واللوحة والترحيب", style = MaterialTheme.typography.titleSmall)
                        }
                        StatusPill("مفعّلة بكل مكان", ShieldEmeraldBright, showDot = false)
                    }
                    Spacer(Modifier.height(10.dp))
                    AsyncImage(
                        model = R.drawable.img_bot_profile,
                        contentDescription = "صورة البوت التي تظهر عند التشغيل واللوحة والترحيب",
                        placeholder = previewBanner,
                        error = previewBanner,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "تظهر تلقائياً عند تشغيل البوت (/start)، وفي لوحة الأزرار، والأوامر، وبوابة الاشتراك الإجباري، ورسائل الترحيب.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Active Groups Preview
        item {
            SectionHeader(
                title = "المجموعات المعزولة (${groups.size})",
                subtitle = "لكل مجموعة قاعدة بيانات وأوامر مستقلة 100%",
                trailing = if (groups.isNotEmpty()) {
                    {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { onOpenGroupsTab() }
                        ) {
                            Text(
                                text = "عرض الكل",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                } else null
            )
        }

        if (groups.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Groups,
                    title = "لا توجد مجموعات مضافة بعد",
                    description = "أضف البوت إلى مجموعتك في تلجرام وارفعه مشرفاً، وستظهر هنا تلقائياً مع إعدادات معزولة فوراً.",
                    action = {
                        Button(onClick = { showAddDialog = true }) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إضافة مجموعة يدوياً")
                        }
                    }
                )
            }
        } else {
            items(groups.take(5), key = { it.chatId }) { group ->
                GroupListRow(group = group, onClick = { onOpenGroup(group.chatId) })
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showAddDialog) {
        AddGroupDialog(onDismiss = { showAddDialog = false }, onConfirm = onAddGroup)
    }
    if (showBroadcastDialog) {
        BroadcastDialog(
            groupCount = groups.size,
            onDismiss = { showBroadcastDialog = false },
            onSend = onBroadcast
        )
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun GroupListRow(
    group: GroupConfigEntity,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("group_row_${group.chatId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (group.isActivated) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (group.chatType == "channel") Icons.Filled.Campaign else Icons.Filled.Groups,
                    contentDescription = group.title,
                    tint = if (group.isActivated) ShieldEmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${if (group.chatType == "channel") "قناة" else "مجموعة"}  •  ID: ${group.chatId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (group.isActivated) "محمي" else "متوقف",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (group.isActivated) ShieldEmeraldBright else GuardAmberBright
                    )
                    Text(
                        text = "مخالفات: ${group.totalBlockedActions}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (group.lockAllChat) {
                        Text(
                            text = "مقفولة ليلياً",
                            style = MaterialTheme.typography.labelMedium,
                            color = GuardCrimsonBright
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = "فتح إعدادات المجموعة",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
