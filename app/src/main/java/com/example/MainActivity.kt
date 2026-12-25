package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.pyhost.ui.PyHostViewModel
import com.example.pyhost.ui.components.QuickDeployDialog
import com.example.pyhost.ui.components.QuickDeployPendingFile
import com.example.pyhost.ui.screens.CodeEditorScreen
import com.example.pyhost.ui.screens.DashboardScreen
import com.example.pyhost.ui.screens.FilesScreen
import com.example.pyhost.ui.screens.ProjectsScreen
import com.example.pyhost.ui.screens.SystemGuideScreen
import com.example.pyhost.ui.screens.VpsScreen
import com.example.ui.theme.PyHostTheme

enum class PyHostTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD(R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    PROJECTS(R.string.nav_projects, Icons.Filled.Code, Icons.Outlined.Code, "nav_projects"),
    FILES(R.string.nav_files, Icons.Filled.Folder, Icons.Outlined.Folder, "nav_files"),
    VPS(R.string.nav_vps, Icons.Filled.Cloud, Icons.Outlined.Cloud, "nav_vps"),
    SYSTEM(R.string.nav_system, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_system")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: PyHostViewModel = viewModel()
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()

            LaunchedEffect(prefs.keepScreenOn) {
                if (prefs.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PyHostTheme(darkTheme = prefs.isDarkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        PyHostAppShell(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun PyHostAppShell(viewModel: PyHostViewModel) {
    val context = LocalContext.current
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val vpsServers by viewModel.vpsServers.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val runningProjects by viewModel.runningProjects.collectAsStateWithLifecycle()
    val logsByProject by viewModel.logsByProject.collectAsStateWithLifecycle()
    val runtimeInfo by viewModel.runtimeInfo.collectAsStateWithLifecycle()
    val transferProgress by viewModel.transferProgress.collectAsStateWithLifecycle()
    val sshState by viewModel.sshState.collectAsStateWithLifecycle()
    val serviceRunning by viewModel.serviceRunning.collectAsStateWithLifecycle()
    val deviceMetrics by viewModel.deviceMetrics.collectAsStateWithLifecycle()
    val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()
    val editorDoc by viewModel.editorDoc.collectAsStateWithLifecycle()
    val replHistory by viewModel.replHistory.collectAsStateWithLifecycle()
    val projectPackages by viewModel.projectPackages.collectAsStateWithLifecycle()
    val isInstallingPackage by viewModel.isInstallingPackage.collectAsStateWithLifecycle()
    val tgTestResult by viewModel.tgTestResult.collectAsStateWithLifecycle()
    val isTestingTg by viewModel.isTestingTg.collectAsStateWithLifecycle()
    val message by viewModel.messageFlow.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(PyHostTab.DASHBOARD) }
    var pendingQuickDeploy by remember { mutableStateOf<QuickDeployPendingFile?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val quickDeployPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val (name, size) = withContext(Dispatchers.IO) {
                    runCatching { viewModel.fileStorage.queryFileMeta(uri) }
                        .getOrDefault("project.py" to -1L)
                }
                pendingQuickDeploy = QuickDeployPendingFile(uri, name, size)
            }
        }
    }
    val launchQuickDeployPicker: () -> Unit = {
        runCatching { quickDeployPicker.launch(arrayOf("*/*")) }
            .onFailure {
                scope.launch {
                    snackbarHostState.showSnackbar("تعذّر فتح مدير الملفات على هذا الجهاز")
                }
            }
    }

    val batchDeployPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.quickDeployBatchIsolated(uris, autoStart = false)
            currentTab = PyHostTab.PROJECTS
        }
    }
    val launchBatchDeployPicker: () -> Unit = {
        runCatching { batchDeployPicker.launch(arrayOf("*/*")) }
            .onFailure {
                scope.launch {
                    snackbarHostState.showSnackbar("تعذّر فتح مدير الملفات على هذا الجهاز")
                }
            }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    LaunchedEffect(message) {
        val m = message
        if (!m.isNullOrBlank()) {
            snackbarHostState.showSnackbar(m)
            viewModel.consumeMessage()
        }
    }

    // Full-screen code editor overlay
    val activeEditor = editorDoc
    if (activeEditor != null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            CodeEditorScreen(
                document = activeEditor,
                fontSizeSp = prefs.terminalFontSizeSp,
                onContentChange = viewModel::updateEditorContent,
                onCheckSyntax = viewModel::checkEditorSyntax,
                onSave = viewModel::saveEditorDocument,
                onClose = viewModel::closeEditor,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    BackHandler(enabled = currentTab != PyHostTab.DASHBOARD && selectedProjectId == null) {
        currentTab = PyHostTab.DASHBOARD
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        PyHostTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0))
                    ) {
                        PyHostTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        PyHostTab.DASHBOARD -> DashboardScreen(
                            projects = projects,
                            runningProjects = runningProjects,
                            runtimeInfo = runtimeInfo,
                            deviceMetrics = deviceMetrics,
                            serviceRunning = serviceRunning,
                            auditLogs = auditLogs,
                            onToggleService = viewModel::toggleForegroundService,
                            onStopAll = viewModel::stopAllProjects,
                            onQuickDeployClick = launchQuickDeployPicker,
                            onOpenProjects = { currentTab = PyHostTab.PROJECTS },
                            onOpenProjectDetail = { id ->
                                viewModel.selectProject(id)
                                currentTab = PyHostTab.PROJECTS
                            },
                            onOpenVps = { currentTab = PyHostTab.VPS },
                            onOpenGuide = { currentTab = PyHostTab.SYSTEM },
                            onStopProject = viewModel::stopProject,
                            onStartProject = viewModel::startProject
                        )

                        PyHostTab.PROJECTS -> ProjectsScreen(
                            projects = projects,
                            selectedProjectId = selectedProjectId,
                            runningProjects = runningProjects,
                            logsByProject = logsByProject,
                            transferProgress = transferProgress,
                            replHistory = replHistory,
                            projectPackages = projectPackages,
                            isInstallingPackage = isInstallingPackage,
                            terminalFontSizeSp = prefs.terminalFontSizeSp,
                            onSelectProject = viewModel::selectProject,
                            onQuickDeployClick = launchQuickDeployPicker,
                            onBatchDeployClick = launchBatchDeployPicker,
                            onCreateProject = viewModel::createProject,
                            onStartAllProjects = viewModel::startAllProjects,
                            onStopAllProjects = viewModel::stopAllProjects,
                            onUpdateProject = viewModel::updateProjectConfig,
                            onDeleteProject = viewModel::deleteProject,
                            onStartProject = viewModel::startProject,
                            onStopProject = viewModel::stopProject,
                            onRestartProject = viewModel::restartProject,
                            onClearLogs = viewModel::clearProjectLogs,
                            onInstallPackage = viewModel::installPackageInProject,
                            onInstallRequirements = viewModel::installProjectRequirements,
                            onUninstallPackage = viewModel::uninstallPackageFromProject,
                            onRefreshPackages = viewModel::refreshProjectPackages,
                            onProjectStorage = viewModel::getProjectStorageSummary,
                            onListFiles = viewModel::listProjectFiles,
                            onListEntries = viewModel::listPythonEntries,
                            onImportFiles = viewModel::importFilesToProject,
                            onCancelUpload = viewModel::cancelLocalUpload,
                            onCreateFile = viewModel::createFile,
                            onCreateFolder = viewModel::createFolder,
                            onDeleteFileItem = viewModel::deleteFileItem,
                            onExtractZip = viewModel::extractZipFile,
                            onOpenEditor = viewModel::openFileInEditor,
                            onShareFile = viewModel::shareSingleFile,
                            onExportProject = viewModel::exportAndShareProject,
                            onOpenLocalPort = viewModel::openLocalPortInBrowser,
                            onRunRepl = viewModel::runReplCommand,
                            onClearRepl = viewModel::clearRepl,
                            isEditableFile = viewModel.fileStorage::isEditableTextFile
                        )

                        PyHostTab.FILES -> FilesScreen(
                            projects = projects,
                            deviceMetrics = deviceMetrics,
                            transferProgress = transferProgress,
                            onListFiles = viewModel::listProjectFiles,
                            onProjectStorage = viewModel::getProjectStorageSummary,
                            onImportFiles = viewModel::importFilesToProject,
                            onCancelUpload = viewModel::cancelLocalUpload,
                            onCreateFile = viewModel::createFile,
                            onCreateFolder = viewModel::createFolder,
                            onDeleteItem = viewModel::deleteFileItem,
                            onExtractZip = viewModel::extractZipFile,
                            onOpenEditor = viewModel::openFileInEditor,
                            onShareFile = viewModel::shareSingleFile,
                            isEditableFile = viewModel.fileStorage::isEditableTextFile,
                            onGoToProjects = { currentTab = PyHostTab.PROJECTS }
                        )

                        PyHostTab.VPS -> VpsScreen(
                            servers = vpsServers,
                            sshState = sshState,
                            terminalFontSizeSp = prefs.terminalFontSizeSp,
                            onSaveServer = viewModel::saveVpsServer,
                            onDeleteServer = viewModel::deleteVpsServer,
                            onConnect = viewModel::connectVps,
                            onDisconnect = viewModel::disconnectVps,
                            onRunCommand = viewModel::runSshCommand,
                            onRefreshMetrics = viewModel::refreshRemoteMetrics,
                            onBrowseDir = viewModel::browseRemoteDir,
                            onUploadFiles = viewModel::uploadToVps,
                            onCancelUpload = viewModel::cancelVpsUpload,
                            onCreateRemoteFolder = viewModel::createRemoteFolder,
                            onDeleteRemoteItem = viewModel::deleteRemoteItem
                        )

                        PyHostTab.SYSTEM -> SystemGuideScreen(
                            prefs = prefs,
                            runtimeInfo = runtimeInfo,
                            tgTestResult = tgTestResult,
                            isTestingTg = isTestingTg,
                            onSetDarkTheme = viewModel::setDarkTheme,
                            onSetWakeLock = viewModel::setWakeLock,
                            onSetWifiLock = viewModel::setWifiLock,
                            onSetAutoBoot = viewModel::setAutoStartOnBoot,
                            onSetKeepScreenOn = viewModel::setKeepScreenOn,
                            onSetTerminalFontSize = viewModel::setTerminalFontSize,
                            onSaveNetworkBypass = viewModel::saveNetworkBypass,
                            onTestTelegramConnection = viewModel::testTelegramConnection,
                            onRefreshRuntime = viewModel::refreshRuntimeInfo,
                            onClearAuditLogs = viewModel::clearAuditLogs,
                            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                        )
                    }
                }
            }
        }
    }

    pendingQuickDeploy?.let { pending ->
        val nextSlot = remember(projects) {
            com.example.pyhost.data.HostingLimits.findNextFreeSlot(projects.map { it.slotNumber })
        }
        QuickDeployDialog(
            pending = pending,
            nextSlotNumber = nextSlot,
            onDismiss = { pendingQuickDeploy = null },
            onConfirmDeploy = { name, section, pyVer, autoReq, autoStart ->
                pendingQuickDeploy = null
                viewModel.quickDeployPyOrZip(
                    uri = pending.uri,
                    projectName = name,
                    sectionName = section,
                    pythonVersion = pyVer,
                    autoInstallRequirements = autoReq,
                    autoStart = autoStart,
                    onProjectOpened = { currentTab = PyHostTab.PROJECTS }
                )
            }
        )
    }
}
