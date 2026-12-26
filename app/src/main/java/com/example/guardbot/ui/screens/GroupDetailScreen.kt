package com.example.guardbot.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.guardbot.data.BannedWordEntity
import com.example.guardbot.data.BotRole
import com.example.guardbot.data.CustomReplyEntity
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.data.GroupMemberRoleEntity
import com.example.guardbot.data.UserWarningEntity
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.GuardAmberBright
import com.example.ui.theme.GuardCrimsonBright
import com.example.ui.theme.MonoIdFamily
import com.example.ui.theme.ShieldEmeraldBright

@Composable
fun GroupDetailScreen(
    group: GroupConfigEntity,
    bannedWords: List<BannedWordEntity>,
    customReplies: List<CustomReplyEntity>,
    roles: List<GroupMemberRoleEntity>,
    warnings: List<UserWarningEntity>,
    onBack: () -> Unit,
    onUpdateGroup: (GroupConfigEntity) -> Unit,
    onToggleAllChatOnTelegram: (GroupConfigEntity, Boolean) -> Unit,
    onSyncGroup: (GroupConfigEntity) -> Unit,
    onSendPanel: (GroupConfigEntity) -> Unit,
    onSendWelcomePreview: (GroupConfigEntity) -> Unit,
    onAddBannedWord: (Long, String, String) -> Unit,
    onRemoveBannedWord: (Long) -> Unit,
    onAddCustomReply: (Long, String, String, Boolean) -> Unit,
    onRemoveCustomReply: (Long) -> Unit,
    onSetRole: (Long, Long, String, BotRole) -> Unit,
    onClearWarning: (Long, Long) -> Unit,
    onDeleteGroup: (Long) -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val tabs = listOf("الأقفال", "الترحيب والكابتشا", "الفلود والإنذار", "الكلمات والردود", "الرتب")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header with isolation badge
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("group_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "عزل مستقل • ID: ${group.chatId}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoIdFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { onSyncGroup(group) }) {
                        Icon(Icons.Filled.Sync, contentDescription = "مزامنة بيانات المجموعة")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف بيانات المجموعة", tint = GuardCrimsonBright)
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusPill(
                        label = if (group.isActivated) "الحماية مفعّلة" else "الحماية معطّلة",
                        color = if (group.isActivated) ShieldEmeraldBright else GuardAmberBright
                    )
                    Text(
                        text = "${group.memberCount} عضو",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onUpdateGroup(group.copy(isActivated = true)) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("group_enable_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (group.isActivated) ShieldEmeraldBright else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (group.isActivated) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تفعيل الحماية", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onUpdateGroup(group.copy(isActivated = false)) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("group_disable_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (!group.isActivated) GuardCrimsonBright else MaterialTheme.colorScheme.outlineVariant
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (!group.isActivated) GuardCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تعطيل الحماية", maxLines = 1)
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSendPanel(group) },
                        modifier = Modifier.weight(1f).testTag("send_panel_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إرسال لوحة الأزرار", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onToggleAllChatOnTelegram(group, !group.lockAllChat) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (group.lockAllChat) "فتح الدردشة" else "قفل الدردشة", maxLines = 1)
                    }
                }
            }
        }

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("group_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> GroupLocksTab(group = group, onUpdateGroup = onUpdateGroup, onToggleAllChat = onToggleAllChatOnTelegram)
            1 -> GroupWelcomeTab(group = group, onUpdateGroup = onUpdateGroup, onSendPreview = onSendWelcomePreview)
            2 -> GroupFloodWarnForceTab(group = group, onUpdateGroup = onUpdateGroup)
            3 -> GroupFiltersTab(
                group = group,
                bannedWords = bannedWords,
                customReplies = customReplies,
                onUpdateGroup = onUpdateGroup,
                onAddBannedWord = onAddBannedWord,
                onRemoveBannedWord = onRemoveBannedWord,
                onAddCustomReply = onAddCustomReply,
                onRemoveCustomReply = onRemoveCustomReply
            )
            4 -> GroupRolesTab(
                group = group,
                roles = roles,
                warnings = warnings,
                onSetRole = onSetRole,
                onClearWarning = onClearWarning
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف بيانات المجموعة المعزولة") },
            text = { Text("سيتم حذف جميع إعدادات وأقفال وردود «${group.title}» من التطبيق فقط دون التأثير على أي مجموعة أخرى.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteGroup(group.chatId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GuardCrimsonBright)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }
}
