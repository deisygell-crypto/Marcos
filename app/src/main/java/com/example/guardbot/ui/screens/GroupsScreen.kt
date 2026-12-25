package com.example.guardbot.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.guardbot.data.GroupConfigEntity
import com.example.guardbot.ui.components.AddGroupDialog
import com.example.guardbot.ui.components.EmptyStateCard

@Composable
fun GroupsScreen(
    groups: List<GroupConfigEntity>,
    onAddGroup: (String) -> Unit,
    onOpenGroup: (Long) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("الكل") }
    var showAdd by remember { mutableStateOf(false) }

    val filters = listOf("الكل", "مجموعات", "قنوات", "مفعّلة")
    val filtered = remember(groups, search, filter) {
        groups.filter { g ->
            val matchText = search.isBlank() ||
                g.title.contains(search, ignoreCase = true) ||
                g.chatId.toString().contains(search) ||
                g.username.contains(search, ignoreCase = true)
            val matchFilter = when (filter) {
                "مجموعات" -> g.chatType != "channel"
                "قنوات" -> g.chatType == "channel"
                "مفعّلة" -> g.isActivated
                else -> true
            }
            matchText && matchFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("المجموعات والقنوات", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "عمل معزول بالكامل — كل جروب له أقفاله وأوامره المستقلة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { showAdd = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("groups_add_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("إضافة")
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ابحث بالاسم أو المعرف أو الآيدي...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters) { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.Groups,
                title = if (groups.isEmpty()) "لا توجد مجموعات مضافة" else "لا توجد نتائج مطابقة",
                description = "ارفع البوت مشرفاً في أي مجموعة أو قناة، أو اضغط إضافة لإدخال الآيدي يدوياً.",
                modifier = Modifier.padding(top = 12.dp),
                action = {
                    Button(onClick = { showAdd = true }) { Text("إضافة مجموعة أو قناة") }
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.chatId }) { group ->
                    GroupListRow(group = group, onClick = { onOpenGroup(group.chatId) })
                }
            }
        }
    }

    if (showAdd) {
        AddGroupDialog(onDismiss = { showAdd = false }, onConfirm = onAddGroup)
    }
}
