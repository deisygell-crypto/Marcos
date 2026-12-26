package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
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
import com.example.guardbot.ui.FactoryViewModel
import com.example.guardbot.ui.GuardViewModel
import com.example.guardbot.ui.screens.CommandsScreen
import com.example.guardbot.ui.screens.DashboardScreen
import com.example.guardbot.ui.screens.FactoryBotDetailScreen
import com.example.guardbot.ui.screens.FactoryScreen
import com.example.guardbot.ui.screens.GroupDetailScreen
import com.example.guardbot.ui.screens.GroupsScreen
import com.example.guardbot.ui.screens.LogsScreen
import com.example.guardbot.ui.screens.SettingsScreen
import com.example.guardbot.ui.screens.SetupScreen
import com.example.ui.theme.GuardBotTheme
import kotlinx.coroutines.launch

enum class GuardTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
    GROUPS(R.string.nav_groups, Icons.Filled.Groups, Icons.Outlined.Groups, "nav_groups"),
    FACTORY(R.string.nav_factory, Icons.Filled.Factory, Icons.Outlined.Factory, "nav_factory"),
    LOGS(R.string.nav_logs, Icons.Filled.History, Icons.Outlined.History, "nav_logs"),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: GuardViewModel = viewModel()
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                GuardBotTheme(darkTheme = prefs.isDarkTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        GuardBotAppShell(viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuardBotAppShell(
    viewModel: GuardViewModel,
    factoryVm: FactoryViewModel = viewModel()
) {
    val context = LocalContext.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val globalDevs by viewModel.globalDevs.collectAsStateWithLifecycle()
    val selectedGroup by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val bannedWords by viewModel.selectedBannedWords.collectAsStateWithLifecycle()
    val customReplies by viewModel.selectedCustomReplies.collectAsStateWithLifecycle()
    val roles by viewModel.selectedRoles.collectAsStateWithLifecycle()
    val warnings by viewModel.selectedWarnings.collectAsStateWithLifecycle()
    val isVerifying by viewModel.isVerifying.collectAsStateWithLifecycle()
    val setupError by viewModel.setupError.collectAsStateWithLifecycle()
    val forceSubTestResult by viewModel.forceSubTestResult.collectAsStateWithLifecycle()
    val isTestingForceSub by viewModel.isTestingForceSub.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val factoryTelemetry by factoryVm.telemetry.collectAsStateWithLifecycle()
    val factoryBots by factoryVm.allBots.collectAsStateWithLifecycle()
    val factoryBusy by factoryVm.isBusy.collectAsStateWithLifecycle()
    val factorySnackbar by factoryVm.snackbar.collectAsStateWithLifecycle()
    val selectedFactoryBot by factoryVm.selectedBot.collectAsStateWithLifecycle()
    val factoryProducts by factoryVm.selectedBotProducts.collectAsStateWithLifecycle()
    val factoryButtons by factoryVm.selectedBotButtons.collectAsStateWithLifecycle()
    val factoryBanned by factoryVm.selectedBotBanned.collectAsStateWithLifecycle()
    val factoryReplies by factoryVm.selectedBotReplies.collectAsStateWithLifecycle()
    val factoryNotes by factoryVm.selectedBotNotes.collectAsStateWithLifecycle()
    val factoryBotLogs by factoryVm.selectedBotLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableStateOf(GuardTab.HOME) }
    var showCommandsOverlay by rememberSaveable { mutableStateOf(false) }

    val notifPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    LaunchedEffect(snackbarMsg) {
        val m = snackbarMsg
        if (!m.isNullOrBlank()) {
            snackbarHostState.showSnackbar(m)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(factorySnackbar) {
        val m = factorySnackbar
        if (!m.isNullOrBlank()) {
            snackbarHostState.showSnackbar(m)
            factoryVm.consumeSnackbar()
        }
    }

    // First-launch Gate: just enter Bot Token & Owner ID and it runs immediately!
    if (!prefs.isConfigured) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                SetupScreen(
                    isVerifying = isVerifying,
                    errorMessage = setupError,
                    onClearError = viewModel::clearSetupError,
                    onVerifyAndStart = viewModel::verifyAndStartBot
                )
            }
        }
        return
    }

    // Full-screen isolated group detail panel
    val activeGroup = selectedGroup
    if (activeGroup != null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                GroupDetailScreen(
                    group = activeGroup,
                    bannedWords = bannedWords,
                    customReplies = customReplies,
                    roles = roles,
                    warnings = warnings,
                    onBack = { viewModel.selectGroup(null) },
                    onUpdateGroup = viewModel::updateGroup,
                    onToggleAllChatOnTelegram = viewModel::toggleLockAllChatOnTelegram,
                    onSyncGroup = viewModel::syncGroupFromTelegram,
                    onSendPanel = viewModel::sendControlPanelToGroup,
                    onSendWelcomePreview = viewModel::sendWelcomePreviewToGroup,
                    onAddBannedWord = viewModel::addBannedWord,
                    onRemoveBannedWord = viewModel::removeBannedWord,
                    onAddCustomReply = viewModel::addCustomReply,
                    onRemoveCustomReply = viewModel::removeCustomReply,
                    onSetRole = viewModel::setMemberRole,
                    onClearWarning = viewModel::clearUserWarning,
                    onDeleteGroup = viewModel::deleteGroupCompletely
                )
            }
        }
        return
    }

    // Full-screen isolated factory child bot detail
    val activeFactoryBot = selectedFactoryBot
    if (activeFactoryBot != null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                FactoryBotDetailScreen(
                    bot = activeFactoryBot,
                    products = factoryProducts,
                    buttons = factoryButtons,
                    bannedWords = factoryBanned,
                    replies = factoryReplies,
                    notes = factoryNotes,
                    logs = factoryBotLogs,
                    onBack = { factoryVm.selectBot(null) },
                    onToggleEnabled = { factoryVm.toggleChildBot(activeFactoryBot) },
                    onRestart = { factoryVm.restartChildBot(activeFactoryBot) },
                    onUpdateBot = factoryVm::updateChildBot,
                    onDeleteBot = { factoryVm.deleteChildBot(activeFactoryBot) },
                    onAddItem = { kind, key, title, body, extra, price ->
                        factoryVm.addItem(activeFactoryBot.botId, kind, key, title, body, extra, price)
                    },
                    onDeleteItem = factoryVm::deleteItem
                )
            }
        }
        return
    }

    if (showCommandsOverlay) {
        BackHandler { showCommandsOverlay = false }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                CommandsScreen(
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
            }
        }
        return
    }

    BackHandler(enabled = currentTab != GuardTab.HOME) {
        currentTab = GuardTab.HOME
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
                        GuardTab.entries.forEach { tab ->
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
                        GuardTab.entries.forEach { tab ->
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
                        GuardTab.HOME -> DashboardScreen(
                            prefs = prefs,
                            telemetry = telemetry,
                            groups = groups,
                            onToggleBot = viewModel::toggleBotService,
                            onAddGroup = viewModel::addGroupManually,
                            onBroadcast = viewModel::sendBroadcastToAllGroups,
                            onOpenGroup = { viewModel.selectGroup(it) },
                            onOpenGroupsTab = { currentTab = GuardTab.GROUPS },
                            onOpenSettings = { currentTab = GuardTab.SETTINGS },
                            onOpenFactory = { currentTab = GuardTab.FACTORY },
                            onOpenCommands = { showCommandsOverlay = true }
                        )

                        GuardTab.GROUPS -> GroupsScreen(
                            groups = groups,
                            onAddGroup = viewModel::addGroupManually,
                            onOpenGroup = { viewModel.selectGroup(it) }
                        )

                        GuardTab.FACTORY -> FactoryScreen(
                            prefs = prefs,
                            telemetry = factoryTelemetry,
                            bots = factoryBots,
                            isBusy = factoryBusy,
                            onSaveMasterToken = factoryVm::saveAndStartMasterFactory,
                            onStartAll = factoryVm::startAllHost,
                            onStopMaster = factoryVm::stopMasterFactory,
                            onClearMaster = factoryVm::clearMasterFactory,
                            onSetMaintenance = factoryVm::setFactoryMaintenance,
                            onSetPublicMode = factoryVm::setFactoryPublicMode,
                            onSetQuota = factoryVm::setFactoryQuota,
                            onSaveForceSub = factoryVm::saveFactoryForceSub,
                            onCreateChildBot = factoryVm::createChildBotFromApp,
                            onToggleChildBot = factoryVm::toggleChildBot,
                            onRestartChildBot = factoryVm::restartChildBot,
                            onOpenBot = { factoryVm.selectBot(it) }
                        )

                        GuardTab.LOGS -> LogsScreen(
                            logs = logs,
                            onClearLogs = viewModel::clearAllLogs
                        )

                        GuardTab.SETTINGS -> SettingsScreen(
                            prefs = prefs,
                            globalDevs = globalDevs,
                            forceSubTestResult = forceSubTestResult,
                            isTestingForceSub = isTestingForceSub,
                            onSetDarkTheme = viewModel::setDarkTheme,
                            onSetAutoBoot = viewModel::setAutoStartOnBoot,
                            onSetChannelUrl = viewModel::setDefaultChannelUrl,
                            onSaveGlobalForceSub = viewModel::saveGlobalForceSub,
                            onTestGlobalForceSub = viewModel::testGlobalForceSubChannel,
                            onAddGlobalDev = viewModel::addGlobalDev,
                            onRemoveGlobalDev = viewModel::removeGlobalDev,
                            onResetBot = viewModel::disconnectAndResetCredentials
                        )
                    }
                }
            }
        }
    }
}
