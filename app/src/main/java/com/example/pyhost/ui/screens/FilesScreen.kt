package com.example.pyhost.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pyhost.data.PyProjectEntity
import com.example.pyhost.engine.LocalFileItem
import com.example.pyhost.engine.TransferProgress
import com.example.pyhost.engine.formatBytes
import com.example.pyhost.service.DeviceMetrics
import com.example.pyhost.ui.components.ClassicEmptyState
import com.example.pyhost.ui.components.LtrText
import com.example.pyhost.ui.components.RackCard
import com.example.pyhost.ui.components.ResourceGaugeRow
import com.example.pyhost.ui.components.SectionHeader
import com.example.pyhost.ui.components.StreamingUploadBanner
import com.example.ui.theme.ServerEmeraldBright
import com.example.ui.theme.WarnAmberBright
import java.io.File

@Composable
fun FilesScreen(
    projects: List<PyProjectEntity>,
    deviceMetrics: DeviceMetrics,
    transferProgress: TransferProgress,
    onListFiles: (String, String) -> List<LocalFileItem>,
    onProjectStorage: (String) -> Pair<Int, Long>,
    onImportFiles: (String, List<android.net.Uri>, String, Boolean, () -> Unit) -> Unit,
    onCancelUpload: () -> Unit,
    onCreateFile: (String, String, String, () -> Unit) -> Unit,
    onCreateFolder: (String, String, String, () -> Unit) -> Unit,
    onDeleteItem: (String, LocalFileItem, () -> Unit) -> Unit,
    onExtractZip: (String, LocalFileItem, String, () -> Unit) -> Unit,
    onOpenEditor: (String, LocalFileItem) -> Unit,
    onShareFile: (File) -> Unit,
    isEditableFile: (String) -> Boolean,
    onGoToProjects: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedProjId by remember(projects) { mutableStateOf(projects.firstOrNull()?.id) }
    var currentSubDir by remember(selectedProjId) { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var autoExtractZip by remember { mutableStateOf(true) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var showCreateFile by remember { mutableStateOf(false) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    val activeProject = projects.firstOrNull { it.id == selectedProjId }

    val files by produceState(
        initialValue = emptyList<LocalFileItem>(),
        key1 = selectedProjId,
        key2 = currentSubDir,
        key3 = refreshKey
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching { selectedProjId?.let { onListFiles(it, currentSubDir) } ?: emptyList() }
                .getOrDefault(emptyList())
        }
    }
    val filteredFiles = remember(files, searchQuery) {
        if (searchQuery.isBlank()) files
        else files.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val totalProjectsSize by produceState(
        initialValue = 0L,
        key1 = projects.size,
        key2 = refreshKey
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching { projects.sumOf { onProjectStorage(it.id).second } }.getOrDefault(0L)
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val pid = selectedProjId ?: return@rememberLauncherForActivityResult
        if (uris.isNotEmpty()) {
            onImportFiles(pid, uris, currentSubDir, autoExtractZip) {
                refreshKey++
            }
        }
    }

    LaunchedEffect(transferProgress.active) {
        if (!transferProgress.active) refreshKey++
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "مدير الملفات والرفع المتدفق",
                icon = Icons.Outlined.Storage,
                subtitle = "ارفع ملفات بايثون أو ZIP أو بيانات ضخمة بأي حجم مباشرة دون استهلاك الذاكرة"
            )
        }

        item {
            RackCard {
                ResourceGaugeRow(
                    label = "مساحة المشاريع المستخدمة (${formatBytes(totalProjectsSize)})",
                    valueText = "${formatBytes(deviceMetrics.storageTotalBytes - deviceMetrics.storageUsedBytes)} متاح",
                    fraction = deviceMetrics.storageFraction,
                    accentColor = ServerEmeraldBright
                )
            }
        }

        if (transferProgress.active) {
            item {
                StreamingUploadBanner(progress = transferProgress, onCancel = onCancelUpload)
            }
        }

        if (projects.isEmpty()) {
            item {
                ClassicEmptyState(
                    icon = Icons.Outlined.Folder,
                    title = "لا يوجد مشروع لحفظ الملفات فيه",
                    description = "أنشئ مشروعاً أولاً في قسم المشاريع لتبدأ برفع ملفات Python أو ZIP بأي حجم.",
                    action = {
                        Button(onClick = onGoToProjects) { Text("الذهاب إلى المشاريع") }
                    }
                )
            }
        } else {
            // Project Selector Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    projects.forEach { proj ->
                        FilterChip(
                            selected = proj.id == selectedProjId,
                            onClick = { selectedProjId = proj.id },
                            label = { Text(proj.name, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            // Action Toolbar
            item {
                RackCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LtrText(
                                text = "/${activeProject?.name ?: ""}/$currentSubDir",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            if (currentSubDir.isNotEmpty()) {
                                TextButton(onClick = {
                                    currentSubDir = currentSubDir.substringBeforeLast('/', "")
                                }) {
                                    Text("رجوع للأعلى")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { pickerLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("files_upload_btn"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("رفع ملفات / ZIP")
                            }
                            OutlinedButton(
                                onClick = { newName = ""; showCreateFile = true },
                                modifier = Modifier.testTag("files_new_file_btn"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.NoteAdd, contentDescription = "ملف جديد", modifier = Modifier.size(18.dp))
                            }
                            OutlinedButton(
                                onClick = { newName = ""; showCreateFolder = true },
                                modifier = Modifier.testTag("files_new_folder_btn"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.CreateNewFolder, contentDescription = "مجلد جديد", modifier = Modifier.size(18.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "فك ضغط ملفات ZIP تلقائياً عند الرفع",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = autoExtractZip,
                                onCheckedChange = { autoExtractZip = it }
                            )
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("بحث في الملفات") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (filteredFiles.isEmpty()) {
                item {
                    ClassicEmptyState(
                        icon = Icons.Outlined.Folder,
                        title = "المجلد فارغ",
                        description = "اضغط «رفع ملفات / ZIP» لاستيراد أي ملف من جهازك مهما كان حجمه."
                    )
                }
            } else {
                items(filteredFiles, key = { it.absolutePath }) { item ->
                    val pid = selectedProjId ?: return@items
                    FileRowCard(
                        item = item,
                        isEditable = isEditableFile(item.name),
                        onClick = {
                            if (item.isDirectory) {
                                currentSubDir = item.relativePath
                            } else if (isEditableFile(item.name)) {
                                onOpenEditor(pid, item)
                            }
                        },
                        onExtract = if (item.extension == "zip") {
                            { onExtractZip(pid, item, currentSubDir) { refreshKey++ } }
                        } else null,
                        onShare = if (!item.isDirectory) {
                            { onShareFile(File(item.absolutePath)) }
                        } else null,
                        onDelete = {
                            onDeleteItem(pid, item) { refreshKey++ }
                        }
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCreateFile && selectedProjId != null) {
        AlertDialog(
            onDismissRequest = { showCreateFile = false },
            title = { Text("إنشاء ملف جديد") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("اسم الملف (مثال: app.py)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val pid = selectedProjId ?: return@Button
                    if (newName.isNotBlank()) {
                        onCreateFile(pid, currentSubDir, newName.trim()) { refreshKey++ }
                    }
                    showCreateFile = false
                }) { Text("إنشاء") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFile = false }) { Text("إلغاء") }
            }
        )
    }

    if (showCreateFolder && selectedProjId != null) {
        AlertDialog(
            onDismissRequest = { showCreateFolder = false },
            title = { Text("إنشاء مجلد جديد") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("اسم المجلد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val pid = selectedProjId ?: return@Button
                    if (newName.isNotBlank()) {
                        onCreateFolder(pid, currentSubDir, newName.trim()) { refreshKey++ }
                    }
                    showCreateFolder = false
                }) { Text("إنشاء") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolder = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun FileRowCard(
    item: LocalFileItem,
    isEditable: Boolean,
    onClick: () -> Unit,
    onExtract: (() -> Unit)?,
    onShare: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val icon = when {
        item.isDirectory -> Icons.Outlined.Folder
        item.extension == "py" -> Icons.Outlined.Code
        item.extension == "zip" -> Icons.Outlined.FolderZip
        item.extension in setOf("tar", "gz", "7z", "rar") -> Icons.Outlined.Archive
        else -> Icons.AutoMirrored.Outlined.InsertDriveFile
    }
    val tint = when {
        item.isDirectory -> WarnAmberBright
        item.extension == "py" -> ServerEmeraldBright
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                Column(modifier = Modifier.weight(1f)) {
                    LtrText(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = when {
                            item.isDirectory -> "مجلد"
                            isEditable -> "${formatBytes(item.sizeBytes)} • قابل للتحرير"
                            else -> formatBytes(item.sizeBytes)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row {
                if (onExtract != null) {
                    IconButton(onClick = onExtract) {
                        Icon(Icons.Outlined.Unarchive, contentDescription = "فك الضغط", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                if (onShare != null) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Outlined.Share, contentDescription = "مشاركة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
