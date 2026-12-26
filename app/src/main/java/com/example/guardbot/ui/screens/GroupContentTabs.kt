package com.example.guardbot.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.guardbot.data.BannedWordEntity
import com.example.guardbot.data.BotRole
import com.example.guardbot.data.CustomReplyEntity
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.data.GroupMemberRoleEntity
import com.example.guardbot.data.UserWarningEntity
import com.example.guardbot.ui.components.AddBannedWordDialog
import com.example.guardbot.ui.components.AddCustomReplyDialog
import com.example.guardbot.ui.components.AddMemberRoleDialog
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.GuardAmberBright
import com.example.ui.theme.GuardCrimsonBright
import com.example.ui.theme.MonoIdFamily
import com.example.ui.theme.ShieldEmeraldBright

@Composable
fun GroupWelcomeTab(
    group: GroupConfigEntity,
    onUpdateGroup: (GroupConfigEntity) -> Unit,
    onSendPreview: (GroupConfigEntity) -> Unit
) {
    var welcomeText by remember(group.chatId, group.welcomeText) { mutableStateOf(group.welcomeText) }
    var btnLabel by remember(group.chatId, group.welcomeButtonLabel) { mutableStateOf(group.welcomeButtonLabel) }
    var btnUrl by remember(group.chatId, group.welcomeButtonUrl) { mutableStateOf(group.welcomeButtonUrl) }
    var rulesText by remember(group.chatId, group.rulesText) { mutableStateOf(group.rulesText) }
    var farewellText by remember(group.chatId, group.farewellText) { mutableStateOf(group.farewellText) }

    val previewBanner = if (LocalInspectionMode.current) painterResource(R.drawable.img_bot_profile) else null

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateGroup(group.copy(welcomePhotoUri = uri.toString(), welcomeWithPhoto = true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Photo Banner Preview & Picker
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("صورة الترحيب", style = MaterialTheme.typography.titleMedium)
                        Switch(checked = group.welcomeWithPhoto, onCheckedChange = { onUpdateGroup(group.copy(welcomeWithPhoto = it)) })
                    }
                    AsyncImage(
                        model = group.welcomePhotoUri ?: R.drawable.img_bot_profile,
                        contentDescription = "صورة الترحيب المختارة",
                        placeholder = previewBanner,
                        error = previewBanner,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تغيير الصورة")
                        }
                        if (group.welcomePhotoUri != null) {
                            OutlinedButton(
                                onClick = { onUpdateGroup(group.copy(welcomePhotoUri = null)) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "استعادة الافتراضية", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Welcome Message Editor
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("رسالة الترحيب", style = MaterialTheme.typography.titleMedium)
                        Switch(checked = group.welcomeEnabled, onCheckedChange = { onUpdateGroup(group.copy(welcomeEnabled = it)) })
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("{mention}", "{name}", "{group}", "{count}", "{id}", "{date}")) { tag ->
                            AssistChip(
                                onClick = { welcomeText = "$welcomeText $tag" },
                                label = { Text(tag, fontFamily = MonoIdFamily) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = welcomeText,
                        onValueChange = { welcomeText = it },
                        label = { Text("نص الترحيب") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = btnLabel,
                        onValueChange = { btnLabel = it },
                        label = { Text("عنوان الزر المرفق بالترحيب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = btnUrl,
                        onValueChange = { btnUrl = it },
                        label = { Text("رابط الزر (اتركه فارغاً لعرض القوانين)") },
                        placeholder = { Text("https://t.me/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onUpdateGroup(
                                    group.copy(
                                        welcomeText = welcomeText,
                                        welcomeButtonLabel = btnLabel,
                                        welcomeButtonUrl = btnUrl.trim()
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("حفظ الترحيب") }
                        OutlinedButton(
                            onClick = { onSendPreview(group.copy(welcomeText = welcomeText, welcomeButtonLabel = btnLabel, welcomeButtonUrl = btnUrl.trim())) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("معاينة")
                        }
                    }
                }
            }
        }

        // Captcha & Farewell
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("التحقق بالكابتشا عند الدخول", style = MaterialTheme.typography.titleMedium)
                            Text("تقييد العضو الجديد حتى يضغط «أنا لست بوت»", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = group.captchaEnabled, onCheckedChange = { onUpdateGroup(group.copy(captchaEnabled = it)) })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("رسالة الوداع عند المغادرة", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = group.farewellEnabled, onCheckedChange = { onUpdateGroup(group.copy(farewellEnabled = it)) })
                    }

                    if (group.farewellEnabled) {
                        OutlinedTextField(
                            value = farewellText,
                            onValueChange = { farewellText = it },
                            label = { Text("نص الوداع") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = { onUpdateGroup(group.copy(farewellText = farewellText)) }, shape = RoundedCornerShape(12.dp)) {
                            Text("حفظ رسالة الوداع")
                        }
                    }
                }
            }
        }

        // Rules Editor
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("قوانين المجموعة", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = rulesText,
                        onValueChange = { rulesText = it },
                        minLines = 3,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdateGroup(group.copy(rulesText = rulesText)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ القوانين") }
                }
            }
        }
    }
}

@Composable
fun GroupFiltersTab(
    group: GroupConfigEntity,
    bannedWords: List<BannedWordEntity>,
    customReplies: List<CustomReplyEntity>,
    onUpdateGroup: (GroupConfigEntity) -> Unit,
    onAddBannedWord: (Long, String, String) -> Unit,
    onRemoveBannedWord: (Long) -> Unit,
    onAddCustomReply: (Long, String, String, Boolean) -> Unit,
    onRemoveCustomReply: (Long) -> Unit
) {
    var showAddWord by remember { mutableStateOf(false) }
    var showAddReply by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banned words section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("الكلمات الممنوعة (${bannedWords.size})", style = MaterialTheme.typography.titleMedium)
                    Text("خاصة بهذه المجموعة فقط", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { showAddWord = true }, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("منع كلمة")
                }
            }
        }

        if (bannedWords.isEmpty()) {
            item {
                Text("لا توجد كلمات ممنوعة مسجلة لهذه المجموعة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(bannedWords, key = { "bw_${it.id}" }) { bw ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(bw.word, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(bw.action, GuardCrimsonBright, showDot = false)
                        IconButton(onClick = { onRemoveBannedWord(bw.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف الكلمة", tint = GuardCrimsonBright)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(6.dp)) }

        // Custom replies section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("الردود المخصصة (${customReplies.size})", style = MaterialTheme.typography.titleMedium)
                    Text("خاصة بهذه المجموعة فقط", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { showAddReply = true }, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة رد")
                }
            }
        }

        if (customReplies.isEmpty()) {
            item {
                Text("لا توجد ردود مخصصة لهذه المجموعة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(customReplies, key = { "cr_${it.id}" }) { cr ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cr.trigger, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(cr.response, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onRemoveCustomReply(cr.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف الرد", tint = GuardCrimsonBright)
                        }
                    }
                }
            }
        }

        // Silent & Delete command toggles
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حصر الأوامر على المدير والمشرفين فقط", style = MaterialTheme.typography.titleSmall)
                            Text("يمنع الأعضاء من استخدام أي أمر أو زر تحكم", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = group.adminOnlyCommands, onCheckedChange = { onUpdateGroup(group.copy(adminOnlyCommands = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("الوضع الصامت (حذف بدون إشعار)", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = group.silentMode, onCheckedChange = { onUpdateGroup(group.copy(silentMode = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("حذف رسائل أوامر المشرفين تلقائياً", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = group.deleteCommandMessages, onCheckedChange = { onUpdateGroup(group.copy(deleteCommandMessages = it)) })
                    }
                }
            }
        }
    }

    if (showAddWord) {
        AddBannedWordDialog(
            onDismiss = { showAddWord = false },
            onConfirm = { w, a -> onAddBannedWord(group.chatId, w, a) }
        )
    }
    if (showAddReply) {
        AddCustomReplyDialog(
            onDismiss = { showAddReply = false },
            onConfirm = { t, r, ex -> onAddCustomReply(group.chatId, t, r, ex) }
        )
    }
}

@Composable
fun GroupRolesTab(
    group: GroupConfigEntity,
    roles: List<GroupMemberRoleEntity>,
    warnings: List<UserWarningEntity>,
    onSetRole: (Long, Long, String, BotRole) -> Unit,
    onClearWarning: (Long, Long) -> Unit
) {
    var showAddRole by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الرتب والأعضاء (${roles.size})", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { showAddRole = true }, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة رتبة")
                }
            }
        }

        if (roles.isEmpty()) {
            item {
                Text("المشرفون الفعليون في تلجرام يحصلون على صلاحياتهم تلقائياً. أضف مميزين أو ملاكاً هنا.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(roles, key = { it.key }) { r ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.displayName.ifBlank { "عضو ${r.userId}" }, style = MaterialTheme.typography.titleSmall)
                            Text("ID: ${r.userId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(
                            label = r.parsedRole.labelAr,
                            color = when (r.parsedRole) {
                                BotRole.BANNED -> GuardCrimsonBright
                                BotRole.MUTED -> GuardAmberBright
                                else -> ShieldEmeraldBright
                            },
                            showDot = false
                        )
                        IconButton(onClick = { onSetRole(group.chatId, r.userId, r.displayName, BotRole.MEMBER) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "إزالة الرتبة", tint = GuardCrimsonBright)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("الإنذارات النشطة (${warnings.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (warnings.isEmpty()) {
            item {
                Text("لا توجد إنذارات مسجلة حالياً.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(warnings, key = { it.key }) { w ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.userName.ifBlank { "عضو ${w.userId}" }, style = MaterialTheme.typography.titleSmall)
                            Text("${w.count}/${group.maxWarnings} • ${w.lastReason}", style = MaterialTheme.typography.bodySmall, color = GuardAmberBright)
                        }
                        OutlinedButton(onClick = { onClearWarning(group.chatId, w.userId) }) {
                            Text("تصفير")
                        }
                    }
                }
            }
        }
    }

    if (showAddRole) {
        AddMemberRoleDialog(
            onDismiss = { showAddRole = false },
            onConfirm = { uid, name, role -> onSetRole(group.chatId, uid, name, role) }
        )
    }
}
