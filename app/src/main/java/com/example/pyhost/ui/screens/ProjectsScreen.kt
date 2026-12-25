package com.example.pyhost.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pyhost.data.HostingLimits
import com.example.pyhost.data.ProjectSection
import com.example.pyhost.data.PyProjectEntity
import com.example.pyhost.data.PythonVersions
import com.example.pyhost.engine.ConsoleLine
import com.example.pyhost.engine.FileStorageManager
import com.example.pyhost.engine.InstalledPackage
import com.example.pyhost.engine.LocalFileItem
import com.example.pyhost.engine.PythonTemplate
import com.example.pyhost.engine.ReplResult
import com.example.pyhost.engine.RunningProjectMeta
import com.example.pyhost.engine.TransferProgress
import com.example.pyhost.engine.formatBytes
import com.example.pyhost.ui.components.ClassicEmptyState
import com.example.pyhost.ui.components.LtrText
import com.example.pyhost.ui.components.RackCard
import com.example.pyhost.ui.components.SectionHeader
import com.example.pyhost.ui.components.StatusLedBadge
import com.example.pyhost.ui.components.StreamingUploadBanner
import com.example.pyhost.ui.components.TerminalBox
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.ServerEmeraldBright
import com.example.ui.theme.TerminalErr
import com.example.ui.theme.TerminalPrompt
import com.example.ui.theme.TerminalText
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.io.File

@Composable
fun ProjectsScreen(
    projects: List<PyProjectEntity>,
    selectedProjectId: String?,
    runningProjects: Map<String, RunningProjectMeta>,
    logsByProject: Map<String, List<ConsoleLine>>,
    transferProgress: TransferProgress,
    replHistory: List<Pair<String, ReplResult>>,
    projectPackages: List<InstalledPackage>,
    isInstallingPackage: Boolean,
    terminalFontSizeSp: Int,
    onSelectProject: (String?) -> Unit,
    onQuickDeployClick: () -> Unit,
    onBatchDeployClick: () -> Unit,
    onCreateProject: (String, String, String, PythonTemplate?, String, String) -> Unit,
    onStartAllProjects: () -> Unit,
    onStopAllProjects: () -> Unit,
    onUpdateProject: (PyProjectEntity) -> Unit,
    onDeleteProject: (PyProjectEntity) -> Unit,
    onStartProject: (PyProjectEntity) -> Unit,
    onStopProject: (PyProjectEntity) -> Unit,
    onRestartProject: (PyProjectEntity) -> Unit,
    onClearLogs: (String) -> Unit,
    onInstallPackage: (String, String) -> Unit,
    onInstallRequirements: (String) -> Unit,
    onUninstallPackage: (String, String) -> Unit,
    onRefreshPackages: (String) -> Unit,
    onProjectStorage: (String) -> Pair<Int, Long>,
    onListFiles: (String, String) -> List<LocalFileItem>,
    onListEntries: (String) -> List<String>,
    onImportFiles: (String, List<Uri>, String, Boolean, () -> Unit) -> Unit,
    onCancelUpload: () -> Unit,
    onCreateFile: (String, String, String, () -> Unit) -> Unit,
    onCreateFolder: (String, String, String, () -> Unit) -> Unit,
    onDeleteFileItem: (String, LocalFileItem, () -> Unit) -> Unit,
    onExtractZip: (String, LocalFileItem, String, () -> Unit) -> Unit,
    onOpenEditor: (String, LocalFileItem) -> Unit,
    onShareFile: (File) -> Unit,
    onExportProject: (PyProjectEntity) -> Unit,
    onOpenLocalPort: (Int) -> Unit,
    onRunRepl: (String) -> Unit,
    onClearRepl: () -> Unit,
    isEditableFile: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val activeProject = projects.firstOrNull { it.id == selectedProjectId }
    if (activeProject != null) {
        ProjectDetailScreen(
            project = activeProject,
            isRunning = runningProjects.containsKey(activeProject.id),
            runningMeta = runningProjects[activeProject.id],
            logs = logsByProject[activeProject.id].orEmpty(),
            transferProgress = transferProgress,
            replHistory = replHistory,
            projectPackages = projectPackages,
            isInstallingPackage = isInstallingPackage,
            terminalFontSizeSp = terminalFontSizeSp,
            onBack = { onSelectProject(null) },
            onStart = { onStartProject(activeProject) },
            onStop = { onStopProject(activeProject) },
            onRestart = { onRestartProject(activeProject) },
            onClearLogs = { onClearLogs(activeProject.id) },
            onInstallPackage = { spec -> onInstallPackage(activeProject.id, spec) },
            onInstallRequirements = { onInstallRequirements(activeProject.id) },
            onUninstallPackage = { name -> onUninstallPackage(activeProject.id, name) },
            onRefreshPackages = { onRefreshPackages(activeProject.id) },
            onUpdateProject = onUpdateProject,
            onDeleteProject = { onDeleteProject(activeProject) },
            onListFiles = { sub -> onListFiles(activeProject.id, sub) },
            onListEntries = { onListEntries(activeProject.id) },
            onImportFiles = { uris, sub, autoUnzip, done -> onImportFiles(activeProject.id, uris, sub, autoUnzip, done) },
            onCancelUpload = onCancelUpload,
            onCreateFile = { sub, name, done -> onCreateFile(activeProject.id, sub, name, done) },
            onCreateFolder = { sub, name, done -> onCreateFolder(activeProject.id, sub, name, done) },
            onDeleteFileItem = { item, done -> onDeleteFileItem(activeProject.id, item, done) },
            onExtractZip = { item, sub, done -> onExtractZip(activeProject.id, item, sub, done) },
            onOpenEditor = { item -> onOpenEditor(activeProject.id, item) },
            onShareFile = onShareFile,
            onExportProject = { onExportProject(activeProject) },
            onOpenLocalPort = onOpenLocalPort,
            onRunRepl = onRunRepl,
            onClearRepl = onClearRepl,
            isEditableFile = isEditableFile,
            modifier = modifier
        )
        return
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteConfirmTarget by remember { mutableStateOf<PyProjectEntity?>(null) }
    var selectedSectionFilter by remember { mutableStateOf<String?>(null) }

    val filteredProjects = remember(projects, selectedSectionFilter) {
        if (selectedSectionFilter == null) projects
        else projects.filter { it.sectionName == selectedSectionFilter }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "الأقسام المعزولة (${projects.size} / ${HostingLimits.MAX_ISOLATED_SLOTS})",
                icon = Icons.Outlined.Layers,
                subtitle = "كل مشروع أو بوت يُرفع يدخل تلقائياً في قسم جديد مستقل تماماً بدون أي تداخل",
                trailing = {
                    Button(
                        onClick = { showCreateDialog = true },
                        enabled = projects.size < HostingLimits.MAX_ISOLATED_SLOTS,
                        modifier = Modifier.testTag("projects_add_btn"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("قسم جديد")
                    }
                }
            )
        }

        // Visual 15-Compartment Isolation Map (3 x 5)
        item {
            val projectsBySlot = remember(projects) {
                projects.filter { it.slotNumber in 1..HostingLimits.MAX_ISOLATED_SLOTS }
                    .associateBy { it.slotNumber }
            }
            RackCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "خريطة التقسيم المعزول (15 قسماً مستقلاً)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "المتاح: ${(HostingLimits.MAX_ISOLATED_SLOTS - projects.size).coerceAtLeast(0)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ServerEmeraldBright
                        )
                    }
                    for (rowIdx in 0 until 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (colIdx in 1..5) {
                                val slot = rowIdx * 5 + colIdx
                                val occupant = projectsBySlot[slot]
                                val isSlotRunning = occupant != null && runningProjects.containsKey(occupant.id)
                                val isSlotErr = occupant != null && !isSlotRunning && occupant.status == "ERROR"
                                val borderColor = when {
                                    isSlotRunning -> ServerEmeraldBright
                                    isSlotErr -> CriticalCrimson
                                    occupant != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                                val bgColor = when {
                                    isSlotRunning -> ServerEmeraldBright.copy(alpha = 0.16f)
                                    isSlotErr -> CriticalCrimson.copy(alpha = 0.14f)
                                    occupant != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                Surface(
                                    onClick = {
                                        if (occupant != null) onSelectProject(occupant.id)
                                        else showCreateDialog = true
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    color = bgColor,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("slot_cell_$slot")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        LtrText(
                                            text = slot.toString().padStart(2, '0'),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSlotRunning) ServerEmeraldBright else if (isSlotErr) CriticalCrimson else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = when {
                                                isSlotRunning -> "نشط"
                                                isSlotErr -> "خطأ"
                                                occupant != null -> "جاهز"
                                                else -> "فارغ"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (occupant == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // One-Tap Upload & Auto-Run .py or .zip Banner (Single + Batch Multi-Project)
        item {
            RackCard(borderColor = ServerEmeraldBright.copy(alpha = 0.55f)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "نشر فوري وعزل تلقائي لملفات .py أو .zip",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "كل ملف ترفعه يُوضع تلقائياً في قسم خاص به مع SQLite و.env وخيوط معزولة (حتى 15 مشروع معاً)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onQuickDeployClick,
                            enabled = projects.size < HostingLimits.MAX_ISOLATED_SLOTS,
                            colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("projects_quick_deploy_btn"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("رفع وتشغيل مشروع")
                        }
                        OutlinedButton(
                            onClick = onBatchDeployClick,
                            enabled = projects.size < HostingLimits.MAX_ISOLATED_SLOTS,
                            modifier = Modifier.testTag("projects_batch_deploy_btn"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("رفع عدة بوتات")
                        }
                    }
                }
            }
        }

        // Batch Concurrent Execution Bar
        if (projects.isNotEmpty()) {
            item {
                RackCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onStartAllProjects,
                            colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("projects_start_all_btn"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تشغيل الكل معاً (${projects.size})")
                        }
                        if (runningProjects.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onStopAllProjects,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CriticalCrimson),
                                border = BorderStroke(1.dp, CriticalCrimson.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("projects_stop_all_btn"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إيقاف (${runningProjects.size})")
                            }
                        }
                    }
                    if (runningProjects.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val ports = runningProjects.values.map { it.assignedPort }.filter { it > 0 }.sorted()
                        Text(
                            text = if (ports.isNotEmpty()) {
                                "يعمل الآن ${runningProjects.size} مشروع بالتوازي بدون تداخل • المنافذ المحجوزة: ${ports.joinToString(", ")}"
                            } else {
                                "يعمل الآن ${runningProjects.size} مشروع في مساحات معزولة بالتوازي"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ServerEmeraldBright
                        )
                    }
                }
            }
        }

        // Section Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedSectionFilter == null,
                    onClick = { selectedSectionFilter = null },
                    label = { Text("الكل (${projects.size})") },
                    modifier = Modifier.height(48.dp)
                )
                ProjectSection.entries.forEach { sec ->
                    val count = projects.count { it.sectionName == sec.name }
                    FilterChip(
                        selected = selectedSectionFilter == sec.name,
                        onClick = { selectedSectionFilter = sec.name },
                        label = { Text("${sec.labelAr} ($count)") },
                        modifier = Modifier.height(48.dp)
                    )
                }
            }
        }

        // Ready Templates Strip
        item {
            Text(
                text = "قوالب حقيقية جاهزة (Flask • HTTP • BeautifulSoup4 • SQLite • Telegram)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileStorageManager.builtInTemplates().forEach { tpl ->
                    Surface(
                        onClick = {
                            onCreateProject(tpl.title, tpl.subtitle, tpl.entryFile, tpl, tpl.sectionName, PythonVersions.LOCAL_EMBEDDED)
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.width(220.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(tpl.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                tpl.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LtrText(
                                    text = tpl.entryFile,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val secLabel = runCatching { ProjectSection.valueOf(tpl.sectionName).labelAr }.getOrDefault("عام")
                                Text(secLabel, style = MaterialTheme.typography.labelMedium, color = ServerEmeraldBright)
                            }
                        }
                    }
                }
            }
        }

        if (filteredProjects.isEmpty()) {
            item {
                ClassicEmptyState(
                    icon = Icons.Outlined.Terminal,
                    title = if (projects.isEmpty()) "أنشئ أول مشروع معزول" else "لا توجد مشاريع في هذا القسم",
                    description = "يمكنك إنشاء عدد غير محدود من المشاريع، كل مشروع له مجلده المستقل وبيئته الخاصة ومكاتبه ومنفذه دون أي تداخل.",
                    action = {
                        Button(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إنشاء مشروع بايثون")
                        }
                    }
                )
            }
        } else {
            items(filteredProjects, key = { it.id }) { proj ->
                val runMeta = runningProjects[proj.id]
                val isRunning = runMeta != null
                val storageSummary by produceState(
                    initialValue = 0 to 0L,
                    key1 = proj.id,
                    key2 = projects.size
                ) {
                    value = withContext(Dispatchers.IO) {
                        runCatching { onProjectStorage(proj.id) }.getOrDefault(0 to 0L)
                    }
                }
                val fileCount = storageSummary.first
                val totalBytes = storageSummary.second
                val secLabel = runCatching { ProjectSection.valueOf(proj.sectionName).labelAr }.getOrDefault("عام")
                val activePort = runMeta?.assignedPort?.takeIf { it > 0 } ?: proj.localPort

                RackCard(
                    borderColor = if (isRunning) ServerEmeraldBright.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = if (isRunning) ServerEmeraldBright.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, if (isRunning) ServerEmeraldBright else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                    ) {
                                        LtrText(
                                            text = proj.displaySectionId,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isRunning) ServerEmeraldBright else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(proj.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(proj.displaySectionLabel, style = MaterialTheme.typography.labelMedium, color = ServerEmeraldBright)
                                    Text(secLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    LtrText("Py ${proj.pythonVersion}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (activePort > 0) {
                                        LtrText("Port $activePort", style = MaterialTheme.typography.labelSmall, color = ServerEmeraldBright)
                                    }
                                }
                            }
                            StatusLedBadge(
                                label = if (isRunning) "يعمل" else if (proj.status == "ERROR") "خطأ" else "متوقف",
                                active = isRunning,
                                isError = !isRunning && proj.status == "ERROR"
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LtrText(
                                text = proj.entryFile,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$fileCount ملف • ${formatBytes(totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSelectProject(proj.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_project_${proj.id}"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Outlined.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("فتح القسم المستقل")
                            }
                            if (isRunning) {
                                Button(
                                    onClick = { onStopProject(proj) },
                                    colors = ButtonDefaults.buttonColors(containerColor = CriticalCrimson),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Outlined.Stop, contentDescription = "إيقاف", modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Button(
                                    onClick = { onStartProject(proj) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = "تشغيل", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { deleteConfirmTarget = proj }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "حذف المشروع", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showCreateDialog) {
        val nextFreeSlot = remember(projects) {
            HostingLimits.findNextFreeSlot(projects.map { it.slotNumber })
        }
        CreateProjectDialog(
            nextSlotNumber = nextFreeSlot,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, entry, tpl, sec, pyVer ->
                onCreateProject(name, desc, entry, tpl, sec, pyVer)
                showCreateDialog = false
            }
        )
    }

    deleteConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            title = { Text("تأكيد حذف المشروع") },
            text = { Text("سيتم إيقاف «${target.name}» وحذف جميع ملفاته ومكاتبه وسجلاته نهائياً.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(target)
                        deleteConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CriticalCrimson)
                ) { Text("حذف نهائي") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTarget = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun CreateProjectDialog(
    nextSlotNumber: Int?,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, PythonTemplate?, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var entry by remember { mutableStateOf("main.py") }
    var selectedSection by remember { mutableStateOf(ProjectSection.GENERAL.name) }
    var selectedPyVer by remember { mutableStateOf(PythonVersions.LOCAL_EMBEDDED) }
    var selectedTemplate by remember { mutableStateOf<PythonTemplate?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (nextSlotNumber != null) {
                    "إنشاء ${HostingLimits.formatSectionLabel(nextSlotNumber)} (${HostingLimits.formatSectionId(nextSlotNumber)})"
                } else {
                    "الأقسام المعزولة ممتلئة (15/15)"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (nextSlotNumber != null) {
                        "سيتم عزل المشروع تلقائياً في ${HostingLimits.formatSectionLabel(nextSlotNumber)} بمجلد وقاعدة بيانات وملفات .env وخيوط مستقلة تماماً."
                    } else {
                        "وصلت للحد الأقصى (${HostingLimits.MAX_ISOLATED_SLOTS} قسم). احذف أحد الأقسام لإضافة مشروع جديد."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (nextSlotNumber != null) ServerEmeraldBright else CriticalCrimson
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المشروع") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_project_name_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = entry,
                    onValueChange = { entry = it },
                    label = { Text("ملف التشغيل الرئيسي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("تصنيف القسم:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ProjectSection.entries.forEach { sec ->
                        FilterChip(
                            selected = selectedSection == sec.name,
                            onClick = { selectedSection = sec.name },
                            label = { Text(sec.labelAr) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text("إصدار Python (محلياً: 3.11 | على VPS: اختياري):", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PythonVersions.VPS_SUPPORTED.forEach { ver ->
                        FilterChip(
                            selected = selectedPyVer == ver,
                            onClick = { selectedPyVer = ver },
                            label = {
                                LtrText(if (ver == PythonVersions.LOCAL_EMBEDDED) "$ver (مدمج)" else "$ver (VPS)")
                            },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Text("أو اختر قالباً جاهزاً:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedTemplate == null,
                        onClick = { selectedTemplate = null },
                        label = { Text("فارغ") },
                        modifier = Modifier.height(48.dp)
                    )
                    FileStorageManager.builtInTemplates().forEach { tpl ->
                        FilterChip(
                            selected = selectedTemplate?.id == tpl.id,
                            onClick = {
                                selectedTemplate = tpl
                                entry = tpl.entryFile
                                selectedSection = tpl.sectionName
                                if (name.isBlank()) name = tpl.title
                            },
                            label = { Text(tpl.title, maxLines = 1) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = name.ifBlank { selectedTemplate?.title ?: "مشروع جديد" }
                    onCreate(finalName, desc, entry, selectedTemplate, selectedSection, selectedPyVer)
                },
                modifier = Modifier.testTag("create_project_confirm_btn")
            ) { Text("إنشاء") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun ProjectDetailScreen(
    project: PyProjectEntity,
    isRunning: Boolean,
    runningMeta: RunningProjectMeta?,
    logs: List<ConsoleLine>,
    transferProgress: TransferProgress,
    replHistory: List<Pair<String, ReplResult>>,
    projectPackages: List<InstalledPackage>,
    isInstallingPackage: Boolean,
    terminalFontSizeSp: Int,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    onClearLogs: () -> Unit,
    onInstallPackage: (String) -> Unit,
    onInstallRequirements: () -> Unit,
    onUninstallPackage: (String) -> Unit,
    onRefreshPackages: () -> Unit,
    onUpdateProject: (PyProjectEntity) -> Unit,
    onDeleteProject: () -> Unit,
    onListFiles: (String) -> List<LocalFileItem>,
    onListEntries: () -> List<String>,
    onImportFiles: (List<Uri>, String, Boolean, () -> Unit) -> Unit,
    onCancelUpload: () -> Unit,
    onCreateFile: (String, String, () -> Unit) -> Unit,
    onCreateFolder: (String, String, () -> Unit) -> Unit,
    onDeleteFileItem: (LocalFileItem, () -> Unit) -> Unit,
    onExtractZip: (LocalFileItem, String, () -> Unit) -> Unit,
    onOpenEditor: (LocalFileItem) -> Unit,
    onShareFile: (File) -> Unit,
    onExportProject: () -> Unit,
    onOpenLocalPort: (Int) -> Unit,
    onRunRepl: (String) -> Unit,
    onClearRepl: () -> Unit,
    isEditableFile: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("وحدة التحكم", "الملفات", "المكاتب (pip)", "الإعدادات", "REPL")
    val clipboard = LocalClipboardManager.current
    val effectivePort = runningMeta?.assignedPort?.takeIf { it > 0 } ?: project.localPort

    var uptimeSec by remember { mutableStateOf(0L) }
    LaunchedEffect(isRunning, runningMeta?.startedAt) {
        while (isRunning && runningMeta != null) {
            uptimeSec = ((System.currentTimeMillis() - runningMeta.startedAt) / 1000L).coerceAtLeast(0L)
            delay(1000)
        }
        if (!isRunning) uptimeSec = 0L
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("project_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                        Column {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isRunning) {
                                    "${project.displaySectionId} • معزول • ${formatUptime(uptimeSec)}" + (if (effectivePort > 0) " • :$effectivePort" else "")
                                } else {
                                    "${project.displaySectionId} • ${project.entryFile} • Py ${project.pythonVersion}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isRunning) ServerEmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(end = 6.dp)) {
                        if (isRunning) {
                            IconButton(onClick = onRestart) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "إعادة تشغيل")
                            }
                            Button(
                                onClick = onStop,
                                colors = ButtonDefaults.buttonColors(containerColor = CriticalCrimson),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("project_stop_btn")
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إيقاف")
                            }
                        } else {
                            Button(
                                onClick = onStart,
                                colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("project_start_btn")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تشغيل")
                            }
                        }
                    }
                }

                PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 8.dp) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            text = { Text(title, maxLines = 1) }
                        )
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                val listState = rememberLazyListState()
                LaunchedEffect(logs.size) {
                    if (logs.isNotEmpty()) listState.animateScrollToItem(logs.size - 1)
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusLedBadge(
                            label = if (isRunning) "يعمل معزولاً • TID ${runningMeta?.threadId ?: 0}" else "متوقف • ${logs.size} سطر",
                            active = isRunning,
                            isError = !isRunning && project.status == "ERROR"
                        )
                        Row {
                            if (effectivePort > 0 && isRunning) {
                                IconButton(onClick = { onOpenLocalPort(effectivePort) }) {
                                    Icon(Icons.Outlined.Language, contentDescription = "فتح الرابط المحلي", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(logs.joinToString("\n") { it.text }))
                            }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ السجلات")
                            }
                            IconButton(onClick = onClearLogs) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = "مسح السجلات")
                            }
                        }
                    }

                    if (effectivePort > 0) {
                        OutlinedButton(
                            onClick = { onOpenLocalPort(effectivePort) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            LtrText("http://127.0.0.1:$effectivePort", color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    TerminalBox(modifier = Modifier.weight(1f)) {
                        if (logs.isEmpty()) {
                            Text(
                                text = "# بيئة معزولة بالكامل. اضغط «تشغيل» لتنفيذ ${project.entryFile} ومراقبة السجلات.",
                                color = TerminalPrompt,
                                fontFamily = MonoCodeFamily,
                                fontSize = terminalFontSizeSp.sp
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                items(logs, key = { it.id }) { line ->
                                    Text(
                                        text = line.text,
                                        color = if (line.isError) TerminalErr else TerminalText,
                                        fontFamily = MonoCodeFamily,
                                        fontSize = terminalFontSizeSp.sp,
                                        lineHeight = (terminalFontSizeSp + 5).sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                var subDir by remember { mutableStateOf("") }
                var refreshKey by remember { mutableIntStateOf(0) }
                var autoUnzip by remember { mutableStateOf(true) }
                var showNewFile by remember { mutableStateOf(false) }
                var showNewFolder by remember { mutableStateOf(false) }
                var nameInput by remember { mutableStateOf("") }

                val itemsList = remember(subDir, refreshKey, project.id) { onListFiles(subDir) }
                val uploader = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                    if (uris.isNotEmpty()) onImportFiles(uris, subDir, autoUnzip) { refreshKey++ }
                }
                LaunchedEffect(transferProgress.active) {
                    if (!transferProgress.active) refreshKey++
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (transferProgress.active) {
                        item { StreamingUploadBanner(transferProgress, onCancelUpload) }
                    }
                    item {
                        RackCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LtrText("/$subDir", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    if (subDir.isNotEmpty()) {
                                        TextButton(onClick = { subDir = subDir.substringBeforeLast('/', "") }) { Text("للأعلى") }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(onClick = { uploader.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("رفع ملف / ZIP")
                                    }
                                    OutlinedButton(onClick = { nameInput = ""; showNewFile = true }) {
                                        Icon(Icons.Outlined.NoteAdd, contentDescription = "ملف جديد", modifier = Modifier.size(18.dp))
                                    }
                                    OutlinedButton(onClick = { nameInput = ""; showNewFolder = true }) {
                                        Icon(Icons.Outlined.CreateNewFolder, contentDescription = "مجلد جديد", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("فك ضغط ZIP تلقائياً", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = autoUnzip, onCheckedChange = { autoUnzip = it })
                                }
                            }
                        }
                    }

                    items(itemsList, key = { it.absolutePath }) { fileItem ->
                        FileRowCard(
                            item = fileItem,
                            isEditable = isEditableFile(fileItem.name),
                            onClick = {
                                if (fileItem.isDirectory) subDir = fileItem.relativePath
                                else if (isEditableFile(fileItem.name)) onOpenEditor(fileItem)
                            },
                            onExtract = if (fileItem.extension == "zip") {
                                { onExtractZip(fileItem, subDir) { refreshKey++ } }
                            } else null,
                            onShare = if (!fileItem.isDirectory) {
                                { onShareFile(File(fileItem.absolutePath)) }
                            } else null,
                            onDelete = { onDeleteFileItem(fileItem) { refreshKey++ } }
                        )
                    }
                }

                if (showNewFile) {
                    AlertDialog(
                        onDismissRequest = { showNewFile = false },
                        title = { Text("إنشاء ملف داخل المشروع") },
                        text = {
                            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("اسم الملف (مثال: bot.py)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        },
                        confirmButton = {
                            Button(onClick = {
                                if (nameInput.isNotBlank()) onCreateFile(subDir, nameInput.trim()) { refreshKey++ }
                                showNewFile = false
                            }) { Text("إنشاء") }
                        },
                        dismissButton = { TextButton(onClick = { showNewFile = false }) { Text("إلغاء") } }
                    )
                }

                if (showNewFolder) {
                    AlertDialog(
                        onDismissRequest = { showNewFolder = false },
                        title = { Text("إنشاء مجلد جديد") },
                        text = {
                            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("اسم المجلد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        },
                        confirmButton = {
                            Button(onClick = {
                                if (nameInput.isNotBlank()) onCreateFolder(subDir, nameInput.trim()) { refreshKey++ }
                                showNewFolder = false
                            }) { Text("إنشاء") }
                        },
                        dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("إلغاء") } }
                    )
                }
            }

            2 -> {
                // REAL Per-Project Isolated PyPI Package Installer Tab
                var pkgInput by remember { mutableStateOf("") }
                val quickPkgs = listOf("arrow", "humanize", "rich", "loguru", "markdown", "validators", "pyjwt", "qrcode", "faker", "tinydb")

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        RackCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeader(
                                    title = "مكاتب المشروع المعزولة (PyPI)",
                                    icon = Icons.Outlined.Extension,
                                    subtitle = "تُثبّت داخل .pyhost_pkgs/ لهذا المشروع فقط دون التأثير على أي مشروع آخر",
                                    trailing = {
                                        IconButton(onClick = onRefreshPackages) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = "تحديث")
                                        }
                                    }
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        OutlinedTextField(
                                            value = pkgInput,
                                            onValueChange = { pkgInput = it },
                                            placeholder = { Text("e.g. arrow or rich==13.9.4") },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("project_pkg_input")
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (pkgInput.isNotBlank()) {
                                                onInstallPackage(pkgInput)
                                                pkgInput = ""
                                            }
                                        },
                                        enabled = !isInstallingPackage,
                                        modifier = Modifier.testTag("project_pkg_install_btn")
                                    ) {
                                        if (isInstallingPackage) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("تثبيت")
                                        }
                                    }
                                }
                                Button(
                                    onClick = onInstallRequirements,
                                    enabled = !isInstallingPackage,
                                    colors = ButtonDefaults.buttonColors(containerColor = ServerEmeraldBright),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("install_requirements_btn")
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("فحص وتثبيت requirements.txt تلقائياً")
                                }
                                Text(
                                    "تثبيت سريع لمكاتب Pure-Python:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    quickPkgs.forEach { q ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { if (!isInstallingPackage) onInstallPackage(q) },
                                            label = { LtrText(q, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                }
                                Text(
                                    "ملاحظة صادقة: الحزم التي تتطلب ترجمة C/CUDA (مثل torch/opencv/pandas) لا تعمل محلياً على أندرويد — استخدم قسم «السيرفرات» لتثبيتها بـ pip3 على VPS.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        RackCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("المكاتب المدمجة المتاحة مسبقاً لجميع المشاريع:", style = MaterialTheme.typography.titleSmall)
                                LtrText(
                                    "requests • flask • httpx • beautifulsoup4 • pyTelegramBotAPI • PyYAML • python-dotenv • schedule • tabulate • colorama • python-dateutil • pytz • toml • packaging • jinja2 • werkzeug • sqlite3 • asyncio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ServerEmeraldBright
                                )
                            }
                        }
                    }

                    if (projectPackages.isEmpty()) {
                        item {
                            ClassicEmptyState(
                                icon = Icons.Outlined.Extension,
                                title = "لا توجد مكاتب إضافية لهذا المشروع",
                                description = "اكتب اسم أي مكتبة Pure-Python بالأعلى لتثبيتها معزولة تماماً داخل هذا المشروع."
                            )
                        }
                    } else {
                        items(projectPackages, key = { it.name }) { pkg ->
                            RackCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            LtrText(pkg.name, style = MaterialTheme.typography.titleSmall)
                                            LtrText("v${pkg.version}", style = MaterialTheme.typography.labelSmall, color = ServerEmeraldBright)
                                        }
                                        if (pkg.summary.isNotBlank()) {
                                            Text(pkg.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                        }
                                    }
                                    IconButton(onClick = { onUninstallPackage(pkg.name) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "إزالة الحزمة", tint = CriticalCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                var name by remember(project.id) { mutableStateOf(project.name) }
                var desc by remember(project.id) { mutableStateOf(project.description) }
                var section by remember(project.id) { mutableStateOf(project.sectionName) }
                var pyVer by remember(project.id) { mutableStateOf(project.pythonVersion) }
                var entry by remember(project.id) { mutableStateOf(project.entryFile) }
                var args by remember(project.id) { mutableStateOf(project.arguments) }
                var portStr by remember(project.id) { mutableStateOf(if (project.localPort > 0) project.localPort.toString() else "") }
                var autoRestart by remember(project.id) { mutableStateOf(project.autoRestart) }
                var autoBoot by remember(project.id) { mutableStateOf(project.autoStartOnBoot) }
                var envText by remember(project.id) {
                    mutableStateOf(
                        runCatching {
                            val obj = JSONObject(project.envVarsJson.ifBlank { "{}" })
                            buildString {
                                obj.keys().forEach { k -> appendLine("$k=${obj.optString(k)}") }
                            }.trimEnd()
                        }.getOrDefault("")
                    )
                }
                val discoveredEntries = remember(project.id) { onListEntries() }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        RackCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المشروع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text("قسم المشروع:", style = MaterialTheme.typography.labelLarge)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ProjectSection.entries.forEach { sec ->
                                        FilterChip(
                                            selected = section == sec.name,
                                            onClick = { section = sec.name },
                                            label = { Text(sec.labelAr) },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                }
                                Text("إصدار Python المستهدف:", style = MaterialTheme.typography.labelLarge)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PythonVersions.VPS_SUPPORTED.forEach { ver ->
                                        FilterChip(
                                            selected = pyVer == ver,
                                            onClick = { pyVer = ver },
                                            label = { LtrText(if (ver == PythonVersions.LOCAL_EMBEDDED) "$ver (مدمج)" else "$ver (VPS)") },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                }
                                OutlinedTextField(value = entry, onValueChange = { entry = it }, label = { Text("ملف التشغيل (Entry File)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                if (discoveredEntries.isNotEmpty()) {
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        discoveredEntries.forEach { file ->
                                            FilterChip(
                                                selected = entry == file,
                                                onClick = { entry = file },
                                                label = { LtrText(file, style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.height(48.dp)
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(value = args, onValueChange = { args = it }, label = { Text("وسائط التشغيل (CLI Arguments)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = portStr, onValueChange = { portStr = it.filter { c -> c.isDigit() } }, label = { Text("المنفذ المفضّل (يُخصص تلقائياً عند التعارض)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }

                    item {
                        RackCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("إعادة التشغيل التلقائي عند العطل", style = MaterialTheme.typography.titleSmall)
                                        Text("يعيد تشغيل السكربت تلقائياً بعد 3 ثوانٍ في حال توقفه بخطأ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = autoRestart, onCheckedChange = { autoRestart = it })
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("تشغيل تلقائي بعد إعادة تشغيل الهاتف", style = MaterialTheme.typography.titleSmall)
                                        Text("يتطلب تفعيل خيار الإقلاع التلقائي في الإعدادات", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked = autoBoot, onCheckedChange = { autoBoot = it })
                                }
                            }
                        }
                    }

                    item {
                        RackCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("متغيرات البيئة المعزولة لهذا المشروع فقط (KEY=VALUE)", style = MaterialTheme.typography.titleSmall)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = envText,
                                        onValueChange = { envText = it },
                                        placeholder = { Text("PORT=8080\nBOT_TOKEN=...") },
                                        minLines = 3,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                val obj = JSONObject()
                                envText.lines().forEach { raw ->
                                    val line = raw.trim()
                                    if (line.isNotEmpty() && line.contains("=") && !line.startsWith("#")) {
                                        val k = line.substringBefore("=").trim()
                                        val v = line.substringAfter("=").trim()
                                        if (k.isNotEmpty()) obj.put(k, v)
                                    }
                                }
                                onUpdateProject(
                                    project.copy(
                                        name = name.trim().ifEmpty { project.name },
                                        description = desc.trim(),
                                        sectionName = section,
                                        pythonVersion = pyVer,
                                        entryFile = entry.trim().ifEmpty { "main.py" },
                                        arguments = args.trim(),
                                        localPort = portStr.toIntOrNull() ?: 0,
                                        autoRestart = autoRestart,
                                        autoStartOnBoot = autoBoot,
                                        envVarsJson = obj.toString()
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ إعدادات المشروع")
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onExportProject, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصدير ZIP")
                            }
                            OutlinedButton(
                                onClick = onDeleteProject,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CriticalCrimson),
                                border = BorderStroke(1.dp, CriticalCrimson.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("حذف المشروع")
                            }
                        }
                    }
                }
            }

            4 -> {
                var input by remember { mutableStateOf("") }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("صدفة Python 3.11 التفاعلية", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = onClearRepl) {
                            Icon(Icons.Outlined.DeleteSweep, contentDescription = "مسح")
                        }
                    }
                    TerminalBox(modifier = Modifier.weight(1f)) {
                        if (replHistory.isEmpty()) {
                            Text(
                                text = ">>> جرّب: import flask, bs4, requests, yaml, telebot; print('OK')",
                                color = TerminalPrompt,
                                fontFamily = MonoCodeFamily,
                                fontSize = terminalFontSizeSp.sp
                            )
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(replHistory.size) { i ->
                                    val (cmd, res) = replHistory[i]
                                    Column {
                                        Text(">>> $cmd", color = TerminalPrompt, fontFamily = MonoCodeFamily, fontSize = terminalFontSizeSp.sp)
                                        if (res.output.isNotEmpty()) {
                                            Text(
                                                res.output,
                                                color = if (res.isError) TerminalErr else TerminalText,
                                                fontFamily = MonoCodeFamily,
                                                fontSize = terminalFontSizeSp.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                placeholder = { Text("print(2 + 2)") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(onClick = {
                            if (input.isNotBlank()) {
                                onRunRepl(input)
                                input = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "تنفيذ", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun formatUptime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
