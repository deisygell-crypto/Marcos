package com.example.guardbot.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.GuardAmberBright
import com.example.ui.theme.GuardCrimsonBright
import com.example.ui.theme.ShieldEmeraldBright

@Composable
fun GroupLocksTab(
    group: GroupConfigEntity,
    onUpdateGroup: (GroupConfigEntity) -> Unit,
    onToggleAllChat: (GroupConfigEntity, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onToggleAllChat(group, true) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("قفل الدردشة")
                }
                OutlinedButton(
                    onClick = { onToggleAllChat(group, false) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("فتح الدردشة")
                }
            }
        }

        item { LockToggleCard("الروابط والمواقع", "منع روابط الدعوة والإنترنت", Icons.Filled.Link, group.lockLinks) { onUpdateGroup(group.copy(lockLinks = it)) } }
        item { LockToggleCard("المعرفات (@username)", "منع ذكر معرفات القنوات والأشخاص", Icons.Filled.AlternateEmail, group.lockUsernames) { onUpdateGroup(group.copy(lockUsernames = it)) } }
        item { LockToggleCard("التوجيه (Forward)", "حذف الرسائل المحوّلة تلقائياً", Icons.Filled.Forward, group.lockForward) { onUpdateGroup(group.copy(lockForward = it)) } }
        item { LockToggleCard("الصور", "منع إرسال الصور لغير المستثنين", Icons.Filled.Photo, group.lockPhotos) { onUpdateGroup(group.copy(lockPhotos = it)) } }
        item { LockToggleCard("الفيديو والنوت", "منع مقاطع الفيديو والرسائل المرئية", Icons.Filled.Videocam, group.lockVideos) { onUpdateGroup(group.copy(lockVideos = it)) } }
        item { LockToggleCard("الملصقات (Stickers)", "حذف الملصقات فور إرسالها", Icons.Filled.StickyNote2, group.lockStickers) { onUpdateGroup(group.copy(lockStickers = it)) } }
        item { LockToggleCard("المتحركات (GIF)", "منع الصور المتحركة", Icons.Filled.Gif, group.lockAnimations) { onUpdateGroup(group.copy(lockAnimations = it)) } }
        item { LockToggleCard("البصمات الصوتية", "منع الرسائل الصوتية", Icons.Filled.Mic, group.lockVoice) { onUpdateGroup(group.copy(lockVoice = it)) } }
        item { LockToggleCard("الصوتيات والموسيقى", "منع الملفات الصوتية", Icons.Filled.Audiotrack, group.lockAudio) { onUpdateGroup(group.copy(lockAudio = it)) } }
        item { LockToggleCard("الملفات والمستندات", "منع إرسال الملفات والـ PDF و APK", Icons.Filled.Description, group.lockDocuments) { onUpdateGroup(group.copy(lockDocuments = it)) } }
        item { LockToggleCard("جهات الاتصال", "منع مشاركة أرقام الهواتف", Icons.Filled.ContactPhone, group.lockContacts) { onUpdateGroup(group.copy(lockContacts = it)) } }
        item { LockToggleCard("الموقع الجغرافي", "منع مشاركة الخرائط والمواقع", Icons.Filled.LocationOn, group.lockLocation) { onUpdateGroup(group.copy(lockLocation = it)) } }
        item { LockToggleCard("البوتات", "طرد البوتات المضافة من قبل الأعضاء", Icons.Filled.SmartToy, group.lockBots) { onUpdateGroup(group.copy(lockBots = it)) } }
        item { LockToggleCard("الألعاب والنرد", "منع رسائل الألعاب العشوائية", Icons.Filled.SportsEsports, group.lockGames) { onUpdateGroup(group.copy(lockGames = it)) } }
        item { LockToggleCard("بوتات الإنلاين", "منع الرسائل المرسلة عبر via_bot", Icons.Filled.SmartToy, group.lockInlineBots) { onUpdateGroup(group.copy(lockInlineBots = it)) } }
        item { LockToggleCard("الاستفتاءات", "منع إنشاء التصويت داخل الجروب", Icons.Filled.Poll, group.lockPolls) { onUpdateGroup(group.copy(lockPolls = it)) } }
        item { LockToggleCard("الهاشتاقات (#)", "منع رسائل الهاشتاق", Icons.Filled.Tag, group.lockHashtags) { onUpdateGroup(group.copy(lockHashtags = it)) } }
        item { LockToggleCard("تعديل الرسائل", "حذف أي رسالة بعد تعديلها", Icons.Filled.Edit, group.lockEdits) { onUpdateGroup(group.copy(lockEdits = it)) } }
        item { LockToggleCard("الرسائل الطويلة (الكلايش)", "أكثر من ${group.maxMessageLength} حرف", Icons.Filled.TextFields, group.lockLongMessages) { onUpdateGroup(group.copy(lockLongMessages = it)) } }
        item { LockToggleCard("اللغة الإنجليزية", "منع الرسائل الإنجليزية", Icons.Filled.Translate, group.lockEnglish) { onUpdateGroup(group.copy(lockEnglish = it)) } }
        item { LockToggleCard("الأرقام الطويلة", "منع نشر أرقام الهواتف والبطاقات", Icons.Filled.Numbers, group.lockNumbers) { onUpdateGroup(group.copy(lockNumbers = it)) } }
        item { LockToggleCard("النص المخفي (Spoiler)", "حذف الرسائل المخفية", Icons.Filled.VisibilityOff, group.lockSpoiler) { onUpdateGroup(group.copy(lockSpoiler = it)) } }
        item { LockToggleCard("حذف إشعارات الدخول", "تنظيف رسائل انضم إلى المجموعة", Icons.Filled.Lock, group.lockJoinService) { onUpdateGroup(group.copy(lockJoinService = it)) } }
        item { LockToggleCard("حذف إشعارات المغادرة", "تنظيف رسائل غادر المجموعة", Icons.Filled.Lock, group.lockLeaveService) { onUpdateGroup(group.copy(lockLeaveService = it)) } }
    }
}

@Composable
private fun LockToggleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    locked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (locked) ShieldEmeraldBright.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (locked) ShieldEmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = locked, onCheckedChange = onToggle)
        }
    }
}

@Composable
fun GroupFloodWarnForceTab(
    group: GroupConfigEntity,
    onUpdateGroup: (GroupConfigEntity) -> Unit
) {
    var forceChannel by remember(group.chatId, group.forceSubChannel) { mutableStateOf(group.forceSubChannel) }
    val actions = listOf("delete" to "حذف", "warn" to "تحذير", "mute" to "كتم", "kick" to "طرد", "ban" to "حظر")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Anti-Flood Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (group.antiFloodEnabled) ShieldEmeraldBright.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مكافحة الإرسال السريع (الفلود)", style = MaterialTheme.typography.titleMedium)
                            Text("رصد وإيقاف الرسائل المتتالية السريعة تلقائياً", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            label = if (group.antiFloodEnabled) "مفعل" else "معطل",
                            color = if (group.antiFloodEnabled) ShieldEmeraldBright else GuardAmberBright
                        )
                    }

                    EnableDisableButtonRow(
                        enabled = group.antiFloodEnabled,
                        enableLabel = "تفعيل الفلود",
                        disableLabel = "تعطيل الفلود",
                        enableTag = "flood_enable_btn",
                        disableTag = "flood_disable_btn",
                        onEnable = { onUpdateGroup(group.copy(antiFloodEnabled = true)) },
                        onDisable = { onUpdateGroup(group.copy(antiFloodEnabled = false)) }
                    )

                    Text("الحد الأقصى للرسائل: ${group.floodMaxMessages} رسائل خلال ${group.floodWindowSeconds} ثوانٍ", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = group.floodMaxMessages.toFloat(),
                        onValueChange = { onUpdateGroup(group.copy(floodMaxMessages = it.toInt())) },
                        valueRange = 2f..12f,
                        steps = 9
                    )

                    Text("العقوبة عند التكرار أو الفلود:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        actions.filter { it.first != "kick" }.forEach { (key, label) ->
                            FilterChip(
                                selected = group.floodAction == key,
                                onClick = { onUpdateGroup(group.copy(floodAction = key)) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("مدة الكتم (عند اختيار عقوبة الكتم):", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 15, 60).forEach { mins ->
                            FilterChip(
                                selected = group.floodMuteMinutes == mins,
                                onClick = { onUpdateGroup(group.copy(floodMuteMinutes = mins)) },
                                label = { Text("${mins} دقيقة") }
                            )
                        }
                    }
                }
            }
        }

        // Anti-Duplicate Repeated Text Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (group.antiDuplicateEnabled) ShieldEmeraldBright.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Repeat, contentDescription = null, tint = if (group.antiDuplicateEnabled) ShieldEmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("منع تكرار نفس الرسالة", style = MaterialTheme.typography.titleMedium)
                                Text("حذف ومعاقبة من يرسل نفس النص عدة مرات متتالية", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusPill(
                            label = if (group.antiDuplicateEnabled) "مفعل" else "معطل",
                            color = if (group.antiDuplicateEnabled) ShieldEmeraldBright else GuardAmberBright
                        )
                    }

                    EnableDisableButtonRow(
                        enabled = group.antiDuplicateEnabled,
                        enableLabel = "تفعيل منع التكرار",
                        disableLabel = "تعطيل منع التكرار",
                        enableTag = "duplicate_enable_btn",
                        disableTag = "duplicate_disable_btn",
                        onEnable = { onUpdateGroup(group.copy(antiDuplicateEnabled = true)) },
                        onDisable = { onUpdateGroup(group.copy(antiDuplicateEnabled = false)) }
                    )

                    Text("عدد التكرارات المسموح قبل تطبيق العقوبة: ${group.duplicateMaxRepeat} مرات", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 4, 5).forEach { count ->
                            FilterChip(
                                selected = group.duplicateMaxRepeat == count,
                                onClick = { onUpdateGroup(group.copy(duplicateMaxRepeat = count)) },
                                label = { Text("$count مرات") }
                            )
                        }
                    }
                }
            }
        }

        // Warnings Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = GuardAmberBright, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("نظام الإنذارات والتحذيرات", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("الحد الأقصى للإنذارات قبل العقوبة: ${group.maxWarnings}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 5, 7).forEach { n ->
                            FilterChip(
                                selected = group.maxWarnings == n,
                                onClick = { onUpdateGroup(group.copy(maxWarnings = n)) },
                                label = { Text("$n إنذارات") }
                            )
                        }
                    }
                    Text("الإجراء التلقائي عند تجاوز الحد:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("mute" to "كتم", "kick" to "طرد", "ban" to "حظر").forEach { (k, label) ->
                            FilterChip(
                                selected = group.warnAction == k,
                                onClick = { onUpdateGroup(group.copy(warnAction = k)) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Force Subscription Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الاشتراك الإجباري في قناة", style = MaterialTheme.typography.titleMedium)
                            Text("منع الكتابة حتى يشترك العضو في قناتك", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            label = if (group.forceSubEnabled) "مفعل" else "معطل",
                            color = if (group.forceSubEnabled) ShieldEmeraldBright else GuardAmberBright
                        )
                    }
                    EnableDisableButtonRow(
                        enabled = group.forceSubEnabled,
                        enableLabel = "تفعيل الاشتراك",
                        disableLabel = "تعطيل الاشتراك",
                        enableTag = "group_fs_enable_btn",
                        disableTag = "group_fs_disable_btn",
                        onEnable = { onUpdateGroup(group.copy(forceSubEnabled = true)) },
                        onDisable = { onUpdateGroup(group.copy(forceSubEnabled = false)) }
                    )
                    OutlinedTextField(
                        value = forceChannel,
                        onValueChange = { forceChannel = it },
                        label = { Text("معرف القناة (مثال: @mychannel)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdateGroup(group.copy(forceSubChannel = forceChannel.trim())) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("حفظ قناة الاشتراك الإجباري")
                    }
                }
            }
        }
    }
}

@Composable
private fun EnableDisableButtonRow(
    enabled: Boolean,
    enableLabel: String,
    disableLabel: String,
    enableTag: String,
    disableTag: String,
    onEnable: () -> Unit,
    onDisable: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onEnable,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag(enableTag),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (enabled) ShieldEmeraldBright else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(enableLabel, maxLines = 1)
        }
        OutlinedButton(
            onClick = onDisable,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag(disableTag),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (!enabled) GuardCrimsonBright else MaterialTheme.colorScheme.outlineVariant
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (!enabled) GuardCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(disableLabel, maxLines = 1)
        }
    }
}
