package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lockphone.data.LockTab
import com.example.lockphone.ui.VaultViewModel
import com.example.lockphone.ui.screens.AuthLockScreen
import com.example.lockphone.ui.screens.DashboardScreen
import com.example.lockphone.ui.screens.FoldersScreen
import com.example.lockphone.ui.screens.SettingsScreen
import com.example.ui.theme.LockPhoneTheme
import com.example.ui.theme.VaultBg
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultElevated
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.VaultEmeraldBright
import com.example.ui.theme.VaultEmeraldSoft
import com.example.ui.theme.VaultSurface
import com.example.ui.theme.VaultTextSecondary

class MainActivity : ComponentActivity() {
    private val viewModel: VaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LockPhoneTheme {
                    LockPhoneRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LockPhoneRoot(viewModel: VaultViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isSettingsLoaded by viewModel.isSettingsLoaded.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isAuthBusy by viewModel.isAuthBusy.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val folderStats by viewModel.folderStats.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(LockTab.HOME) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        viewModel.isLaunchingSystemPicker = false
        if (uri != null) {
            viewModel.addProtectedFolder(uri)
        }
    }

    val openFolderPicker: () -> Unit = {
        viewModel.isLaunchingSystemPicker = true
        folderPicker.launch(null)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    if (!isSettingsLoaded) {
        Surface(color = VaultBg, modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VaultEmerald)
            }
        }
        return
    }

    if (!isUnlocked) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = VaultBg,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = VaultElevated,
                        contentColor = Color.White,
                        actionColor = VaultCyan
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AuthLockScreen(
                    isSetupMode = !settings.isPasswordSet,
                    isBusy = isAuthBusy,
                    errorMessage = authError,
                    lockoutUntilMs = settings.lockoutUntilMs,
                    onSetupPassword = viewModel::setupMasterPassword,
                    onUnlock = viewModel::unlockWithPassword,
                    onClearError = viewModel::clearAuthError
                )
            }
        }
        return
    }

    BackHandler(enabled = currentTab != LockTab.HOME) {
        currentTab = LockTab.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = VaultBg,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = VaultElevated,
                        contentColor = Color.White,
                        actionColor = VaultCyan
                    )
                }
            },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = currentTab.titleAr,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = VaultBg)
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = VaultSurface) {
                        LockTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelAr
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VaultEmeraldBright,
                                    selectedTextColor = VaultEmeraldBright,
                                    indicatorColor = VaultEmeraldSoft,
                                    unselectedIconColor = VaultTextSecondary,
                                    unselectedTextColor = VaultTextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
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
                    NavigationRail(containerColor = VaultSurface) {
                        LockTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.labelAr
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VaultEmeraldBright,
                                    selectedTextColor = VaultEmeraldBright,
                                    indicatorColor = VaultEmeraldSoft,
                                    unselectedIconColor = VaultTextSecondary,
                                    unselectedTextColor = VaultTextSecondary
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 700.dp)
                    ) {
                        when (currentTab) {
                            LockTab.HOME -> DashboardScreen(
                                folders = folderStats,
                                latestLog = settings.logs.firstOrNull(),
                                progress = progress,
                                isScanning = isScanning,
                                onAddFolder = openFolderPicker,
                                onRefresh = viewModel::refreshAllStats,
                                onEncryptAll = viewModel::encryptAllFolders,
                                onDecryptAll = viewModel::decryptAllFolders,
                                onCancelOp = viewModel::cancelActiveOperation,
                                onOpenFoldersTab = { currentTab = LockTab.FOLDERS },
                                onLockAppNow = viewModel::lockNow
                            )

                            LockTab.FOLDERS -> FoldersScreen(
                                folders = folderStats,
                                isBusy = progress.isRunning,
                                isScanning = isScanning,
                                onAddFolder = openFolderPicker,
                                onRefresh = viewModel::refreshAllStats,
                                onEncryptFolder = viewModel::encryptSingleFolder,
                                onDecryptFolder = viewModel::decryptSingleFolder,
                                onRemoveFolder = viewModel::removeFolder
                            )

                            LockTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                totalEncryptedCount = folderStats.sumOf { it.encryptedCount },
                                onToggleAutoLock = viewModel::toggleAutoLock,
                                onToggleHideNames = viewModel::toggleHideFileNames,
                                onChangePassword = viewModel::changeMasterPassword,
                                onLockNow = viewModel::lockNow,
                                onClearLogs = viewModel::clearLogs
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: LockTab, selected: Boolean): ImageVector = when (tab) {
    LockTab.HOME -> if (selected) Icons.Filled.Lock else Icons.Outlined.Lock
    LockTab.FOLDERS -> if (selected) Icons.Filled.FolderOpen else Icons.Outlined.FolderOpen
    LockTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}
