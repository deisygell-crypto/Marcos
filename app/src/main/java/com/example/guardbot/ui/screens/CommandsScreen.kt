package com.example.guardbot.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.guardbot.data.CommandCatalog
import com.example.guardbot.ui.components.StatusPill
import com.example.ui.theme.MonoIdFamily
import com.example.ui.theme.TelegramCyanBright

@Composable
fun CommandsScreen(onNotify: (String) -> Unit) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("الكل") }

    val filtered = remember(search, category) {
        CommandCatalog.allCommands.filter { cmd ->
            val matchCat = category == "الكل" || cmd.category == category
            val matchText = search.isBlank() ||
                cmd.syntax.contains(search, ignoreCase = true) ||
                cmd.description.contains(search, ignoreCase = true)
            matchCat && matchText
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text("دليل الأوامر الشامل", style = MaterialTheme.typography.headlineSmall)
        Text(
            "جميع الأوامر تعمل داخل تلجرام بالعربية أو الإنجليزية مع نسخ فوري",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ابحث عن أمر مثل: حظر، كتم، قفل...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CommandCatalog.categories) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { "${it.category}_${it.syntax}" }) { cmd ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = cmd.syntax,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoIdFamily),
                                    color = TelegramCyanBright
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = cmd.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(cmd.category, MaterialTheme.colorScheme.primary, showDot = false)
                                StatusPill("الصلاحية: ${cmd.minRole}", MaterialTheme.colorScheme.secondary, showDot = false)
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val copyText = cmd.syntax.substringBefore("/").trim()
                                cm.setPrimaryClip(ClipData.newPlainText("command", copyText))
                                onNotify("تم نسخ الأمر: $copyText")
                            }
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ الأمر", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
