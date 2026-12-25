package com.example.pyhost.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.pyhost.data.VpsAuthType
import com.example.pyhost.data.VpsServerEntity
import com.example.pyhost.engine.RemoteFileItem
import com.example.pyhost.engine.SshState
import com.example.pyhost.engine.formatBytes
import com.example.pyhost.ui.components.ClassicEmptyState
import com.example.pyhost.ui.components.LtrText
import com.example.pyhost.ui.components.RackCard
import com.example.pyhost.ui.components.ResourceGaugeRow
import com.example.pyhost.ui.components.StatusLedBadge
import com.example.pyhost.ui.components.StreamingUploadBanner
import com.example.pyhost.ui.components.TerminalBox
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.ServerEmeraldBright
import com.example.ui.theme.TerminalErr
import com.example.ui.theme.TerminalPrompt
import com.example.ui.theme.TerminalText
import com.example.ui.theme.WarnAmberBright

@Composable
fun VpsScreen(
    servers: List<VpsServerEntity>,
    sshState: SshState,
    terminalFontSizeSp: Int,
    onSaveServer: (String?, String, String, Int, String, VpsAuthType, String, String, String) -> Unit,
    onDeleteServer: (VpsServerEntity) -> Unit,
    onConnect: (VpsServerEntity) -> Unit,
    onDisconnect: () -> Unit,
    onRunCommand: (String) -> Unit,
    onRefreshMetrics: () -> Unit,
    onBrowseDir: (String) -> Unit,
    onUploadFiles: (List<Uri>, String) -> Unit,
    onCancelUpload: () -> Unit,
    onCreateRemoteFolder: (String) -> Unit,
    onDeleteRemoteItem: (RemoteFileItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vps_rack)
    } else null

    val connected = sshState.connectedServer
    if (connected != null) {
        val tabs = listOf("الطرفية SSH", "ملفات SFTP", "الموارد")
        val uploader = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) onUploadFiles(uris, sshState.currentRemoteDir)
        }
        var cmdInput by remember { mutableStateOf("") }
        var showMkdir by remember { mutableStateOf(false) }
        var dirName by remember { mutableStateOf("") }

        Column(modifier = modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(connected.label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                StatusLedBadge(label = "متصل SSH", active = true)
                            }
                            LtrText(
                                text = "${connected.username}@${connected.host}:${connected.port}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onDisconnect,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CriticalCrimson),
                            border = BorderStroke(1.dp, CriticalCrimson.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("قطع")
                        }
                    }
                    PrimaryTabRow(selectedTabIndex = activeTab) {
                        tabs.forEachIndexed { idx, title ->
                            Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(title) })
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    var targetPyVer by remember { mutableStateOf("3.12") }
                    val pyVersions = listOf("3.10", "3.11", "3.12", "3.13")
                    val quickCmds = listOf(
                        "ls -la",
                        "python3 --version",
                        "ps aux | grep python",
                        "free -m",
                        "df -h",
                        ".venv/bin/pip install -r requirements.txt",
                        "nohup .venv/bin/python -u main.py > app.log 2>&1 &"
                    )
                    val listState = rememberLazyListState()
                    LaunchedEffect(sshState.terminalLines.size) {
                        if (sshState.terminalLines.isNotEmpty()) {
                            listState.animateScrollToItem(sshState.terminalLines.size - 1)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Real Multi-Version Isolated venv Builder on Remote VPS
                        RackCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "تجهيز إصدار Python + بيئة معزولة (.venv) على السيرفر:",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    pyVersions.forEach { ver ->
                                        FilterChip(
                                            selected = targetPyVer == ver,
                                            onClick = { targetPyVer = ver },
                                            label = { LtrText("Python $ver", style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.height(48.dp)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val cmd = "(command -v python$targetPyVer || (sudo apt-get update && sudo apt-get install -y python$targetPyVer python$targetPyVer-venv)) && python$targetPyVer -m venv .venv && .venv/bin/python -m pip install --upgrade pip"
                                            onRunCommand(cmd)
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("إنشاء .venv")
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickCmds.forEach { q ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onRunCommand(q) },
                                    label = { LtrText(q, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }

                        TerminalBox(modifier = Modifier.weight(1f)) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                items(sshState.terminalLines, key = { it.id }) { line ->
                                    Text(
                                        text = line.text,
                                        color = when {
                                            line.isError -> TerminalErr
                                            line.isCommand -> TerminalPrompt
                                            else -> TerminalText
                                        },
                                        fontFamily = MonoCodeFamily,
                                        fontSize = terminalFontSizeSp.sp,
                                        lineHeight = (terminalFontSizeSp + 5).sp
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = cmdInput,
                                    onValueChange = { cmdInput = it },
                                    placeholder = { Text("bash command...") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoCodeFamily),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(onClick = {
                                if (cmdInput.isNotBlank()) {
                                    onRunCommand(cmdInput)
                                    cmdInput = ""
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "تنفيذ", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                1 -> {
                    // Remote SFTP File Manager + Huge Streaming Upload
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (sshState.uploadProgress.active) {
                            item { StreamingUploadBanner(sshState.uploadProgress, onCancelUpload) }
                        }
                        item {
                            RackCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        LtrText(
                                            text = sshState.currentRemoteDir,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (sshState.currentRemoteDir != "/") {
                                            TextButton(onClick = {
                                                val parent = sshState.currentRemoteDir.trimEnd('/').substringBeforeLast('/', "/").ifEmpty { "/" }
                                                onBrowseDir(parent)
                                            }) { Text("للأعلى") }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { uploader.launch(arrayOf("*/*")) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("رفع متدفق إلى VPS")
                                        }
                                        OutlinedButton(onClick = { dirName = ""; showMkdir = true }) {
                                            Icon(Icons.Outlined.CreateNewFolder, contentDescription = "مجلد جديد", modifier = Modifier.size(18.dp))
                                        }
                                        OutlinedButton(onClick = { onBrowseDir(sshState.currentRemoteDir) }) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = "تحديث", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        items(sshState.remoteFiles, key = { it.fullPath }) { item ->
                            Surface(
                                onClick = { if (item.isDirectory) onBrowseDir(item.fullPath) },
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
                                        Icon(
                                            imageVector = if (item.isDirectory) Icons.Outlined.Folder else Icons.AutoMirrored.Outlined.InsertDriveFile,
                                            contentDescription = null,
                                            tint = if (item.isDirectory) WarnAmberBright else MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            LtrText(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                            LtrText(
                                                "${item.permissions} • ${if (item.isDirectory) "DIR" else formatBytes(item.sizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteRemoteItem(item) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "حذف", tint = CriticalCrimson)
                                    }
                                }
                            }
                        }
                    }

                    if (showMkdir) {
                        AlertDialog(
                            onDismissRequest = { showMkdir = false },
                            title = { Text("إنشاء مجلد على VPS") },
                            text = {
                                OutlinedTextField(
                                    value = dirName,
                                    onValueChange = { dirName = it },
                                    label = { Text("اسم المجلد") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            confirmButton = {
                                Button(onClick = {
                                    if (dirName.isNotBlank()) onCreateRemoteFolder(dirName.trim())
                                    showMkdir = false
                                }) { Text("إنشاء") }
                            },
                            dismissButton = { TextButton(onClick = { showMkdir = false }) { Text("إلغاء") } }
                        )
                    }
                }

                2 -> {
                    // Remote Linux Telemetry
                    val m = sshState.metrics
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("موارد السيرفر الحقيقية", style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(onClick = onRefreshMetrics) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تحديث")
                                }
                            }
                        }
                        item {
                            RackCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LtrText("OS: ${m.osInfo}", color = MaterialTheme.colorScheme.onSurface)
                                    LtrText("Python: ${m.pythonVersion}", color = ServerEmeraldBright)
                                    LtrText("CPU: ${m.cpuCores} | Uptime: ${m.uptime}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    ResourceGaugeRow("ذاكرة السيرفر (RAM)", m.memorySummary, m.memoryUsedPercent, MaterialTheme.colorScheme.primary)
                                    ResourceGaugeRow("مساحة القرص (/)", m.diskSummary, m.diskUsedPercent, ServerEmeraldBright)
                                }
                            }
                        }
                        item {
                            RackCard {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("عمليات Python النشطة (${m.runningPythonProcs.size})", style = MaterialTheme.typography.titleSmall)
                                    if (m.runningPythonProcs.isEmpty()) {
                                        Text("لا توجد عمليات بايثون جارية حالياً على السيرفر.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        TerminalBox {
                                            m.runningPythonProcs.forEach { proc ->
                                                LtrText(proc, style = MaterialTheme.typography.labelSmall, color = TerminalText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Disconnected: Saved VPS Profiles List
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.large)
            ) {
                AsyncImage(
                    model = R.drawable.img_vps_rack,
                    contentDescription = "سيرفرات VPS البعيدة",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x55090C10), Color(0xEB0D1117)))
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text("إدارة سيرفرات VPS الحقيقية", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(
                        "اتصال SSH و SFTP مشفّر • رفع ملفات بأي حجم • تشغيل Python 24/7 على السحابة",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD0D7DE)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("vps_add_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إضافة سيرفر VPS")
                    }
                }
            }
        }

        if (sshState.isConnecting) {
            item {
                RackCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text("جارٍ إنشاء اتصال SSH آمن...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (!sshState.error.isNullOrBlank()) {
            item {
                RackCard(borderColor = CriticalCrimson) {
                    Text("خطأ في الاتصال: ${sshState.error}", style = MaterialTheme.typography.bodySmall, color = CriticalCrimson)
                }
            }
        }

        if (servers.isEmpty()) {
            item {
                ClassicEmptyState(
                    icon = Icons.Outlined.Cloud,
                    title = "لا توجد سيرفرات VPS محفوظة",
                    description = "أضف أي سيرفر Linux (مثل Oracle Cloud Always Free أو Google Cloud e2-micro أو Termux SSH) لرفع ملفاتك وإدارتها بسهولة. بيانات الدخول تُشفّر محلياً بمفاتيح Android Keystore AES-256.",
                    action = {
                        Button(onClick = { showAddDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة أول سيرفر")
                        }
                    }
                )
            }
        } else {
            items(servers, key = { it.id }) { srv ->
                RackCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(srv.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                LtrText(
                                    "${srv.username}@${srv.host}:${srv.port}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            StatusLedBadge(
                                label = if (srv.authType == VpsAuthType.PRIVATE_KEY.name) "SSH Key" else "Password",
                                active = false
                            )
                        }
                        if (srv.notes.isNotBlank()) {
                            Text(srv.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onConnect(srv) },
                                modifier = Modifier.weight(1f),
                                enabled = !sshState.isConnecting
                            ) {
                                Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اتصال SSH / SFTP")
                            }
                            IconButton(onClick = { onDeleteServer(srv) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "حذف السيرفر", tint = CriticalCrimson)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddDialog) {
        AddVpsDialog(
            onDismiss = { showAddDialog = false },
            onSave = { label, host, port, user, authType, secret, workDir, notes ->
                onSaveServer(null, label, host, port, user, authType, secret, workDir, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddVpsDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, VpsAuthType, String, String, String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var user by remember { mutableStateOf("ubuntu") }
    var authType by remember { mutableStateOf(VpsAuthType.PASSWORD) }
    var secret by remember { mutableStateOf("") }
    var workDir by remember { mutableStateOf("~") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة سيرفر VPS حقيقي (SSH)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("اسم تعريفي (مثال: Oracle Free)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host / IP Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = port, onValueChange = { port = it.filter { c -> c.isDigit() } }, label = { Text("Port") }, singleLine = true, modifier = Modifier.width(88.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = authType == VpsAuthType.PASSWORD,
                        onClick = { authType = VpsAuthType.PASSWORD },
                        label = { Text("كلمة مرور") },
                        modifier = Modifier.height(48.dp)
                    )
                    FilterChip(
                        selected = authType == VpsAuthType.PRIVATE_KEY,
                        onClick = { authType = VpsAuthType.PRIVATE_KEY },
                        label = { Text("مفتاح SSH (PEM)") },
                        modifier = Modifier.height(48.dp)
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (authType == VpsAuthType.PASSWORD) {
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = it },
                            label = { Text("Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = it },
                            label = { Text("Private Key (-----BEGIN ...)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(value = workDir, onValueChange = { workDir = it }, label = { Text("Remote Work Directory") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (host.isNotBlank()) {
                        onSave(label, host, port.toIntOrNull() ?: 22, user, authType, secret, workDir, notes)
                    }
                }
            ) { Text("حفظ وتشفير") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
