package com.example.guardbot.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.guardbot.data.BotRole
import com.example.ui.theme.MonoIdFamily

@Composable
fun AddGroupDialog(
    onDismiss: () -> Unit,
    onConfirm: (identifier: String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة مجموعة أو قناة") },
        text = {
            Column {
                Text("أدخل آيدي المجموعة (-100...) أو معرف القناة/المجموعة (@username). يجب أن يكون البوت مضافاً كمشرف فيها.")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("الآيدي أو المعرف") },
                    placeholder = { Text("@mygroup أو -1001234567890", fontFamily = MonoIdFamily) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_group_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(input)
                    onDismiss()
                },
                enabled = input.isNotBlank(),
                modifier = Modifier.testTag("add_group_confirm")
            ) { Text("جلب وإضافة") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun BroadcastDialog(
    groupCount: Int,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var message by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إرسال إذاعة لجميع المجموعات ($groupCount)") },
        text = {
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("نص الإعلان") },
                placeholder = { Text("اكتب الرسالة التي ستصل لكل المجموعات والقنوات...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("broadcast_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onSend(message)
                    onDismiss()
                },
                enabled = message.isNotBlank(),
                modifier = Modifier.testTag("broadcast_confirm")
            ) { Text("إرسال الآن") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun AddBannedWordDialog(
    onDismiss: () -> Unit,
    onConfirm: (word: String, action: String) -> Unit
) {
    var word by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("delete") }
    val actions = listOf("delete" to "حذف", "warn" to "تحذير", "mute" to "كتم", "ban" to "حظر")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة كلمة ممنوعة لهذه المجموعة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("الكلمة أو الجملة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("العقوبة عند كتابتها:")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    actions.forEach { (key, label) ->
                        FilterChip(
                            selected = action == key,
                            onClick = { action = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(word, action)
                    onDismiss()
                },
                enabled = word.isNotBlank()
            ) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun AddCustomReplyDialog(
    onDismiss: () -> Unit,
    onConfirm: (trigger: String, response: String, matchExact: Boolean) -> Unit
) {
    var trigger by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var matchExact by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة رد تلقائي مخصص") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("الكلمة المحفزة (مثل: مرحبا)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = response,
                    onValueChange = { response = it },
                    label = { Text("رد البوت (يدعم {mention} و {name})") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تطابق تام مع الكلمة فقط")
                    Switch(checked = matchExact, onCheckedChange = { matchExact = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(trigger, response, matchExact)
                    onDismiss()
                },
                enabled = trigger.isNotBlank() && response.isNotBlank()
            ) { Text("حفظ الرد") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun AddMemberRoleDialog(
    onDismiss: () -> Unit,
    onConfirm: (userId: Long, name: String, role: BotRole) -> Unit
) {
    var idText by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(BotRole.VIP) }
    val selectable = listOf(BotRole.VIP, BotRole.ADMIN, BotRole.OWNER)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ترقية عضو في هذه المجموعة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = idText,
                    onValueChange = { idText = it.filter { c -> c.isDigit() } },
                    label = { Text("آيدي العضو") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("الاسم (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectable.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.labelAr) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uid = idText.toLongOrNull() ?: return@Button
                    onConfirm(uid, name.ifBlank { "عضو $uid" }, role)
                    onDismiss()
                },
                enabled = idText.toLongOrNull() != null
            ) { Text("تعيين الرتبة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
