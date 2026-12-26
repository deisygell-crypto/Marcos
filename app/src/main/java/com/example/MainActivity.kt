package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.netpulse.ui.NetPulseViewModel
import com.example.netpulse.ui.screens.CaptureScreen
import com.example.netpulse.ui.screens.FlowDetailScreen
import com.example.netpulse.ui.screens.InterceptScreen
import com.example.netpulse.ui.screens.RepeaterScreen
import com.example.netpulse.ui.screens.SettingsScreen
import com.example.netpulse.ui.screens.ToolsScreen
import com.example.netpulse.vpn.NetPulseVpnService
import com.example.ui.theme.NetPulseTheme

private data class NavDestination(
    val index: Int,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavDestination(0, R.string.nav_capture, Icons.Filled.Radar, Icons.Outlined.Radar, "nav_capture"),
    NavDestination(1, R.string.nav_intercept, Icons.Filled.PauseCircle, Icons.Outlined.PauseCircle, "nav_intercept"),
    NavDestination(2, R.string.nav_repeater, Icons.Filled.Replay, Icons.Outlined.Replay, "nav_repeater"),
    NavDestination(3, R.string.nav_tools, Icons.Filled.Build, Icons.Outlined.Build, "nav_tools"),
    NavDestination(4, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {
    private val viewModel: NetPulseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NetPulseTheme(darkTheme = prefs.darkTheme) {
                    NetPulseRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun NetPulseRoot(viewModel: NetPulseViewModel) {
    val context = LocalContext.current
    val app = context.applicationContext as NetPulseApp
    val snackbarHostState = remember { SnackbarHostState() }

    val activeTab by viewModel.activeNavTab.collectAsStateWithLifecycle()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isVpnActive by viewModel.isVpnActive.collectAsStateWithLifecycle()
    val filteredFlows by viewModel.filteredFlows.collectAsStateWithLifecycle()
    val rawFlows by viewModel.rawFlows.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val isRunningSelfTest by viewModel.isRunningSelfTest.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val selectedFlow by viewModel.selectedFlow.collectAsStateWithLifecycle()
    val pendingIntercepts by viewModel.pendingIntercepts.collectAsStateWithLifecycle()
    val rewriteRules by viewModel.rewriteRules.collectAsStateWithLifecycle()
    val breakpointRules by viewModel.breakpointRules.collectAsStateWithLifecycle()
    val repeaterTabs by viewModel.repeaterTabs.collectAsStateWithLifecycle()
    val activeRepeaterTabId by viewModel.activeRepeaterTabId.collectAsStateWithLifecycle()
    val isSendingRepeater by viewModel.isSendingRepeater.collectAsStateWithLifecycle()
    val caInfo by viewModel.caInfo.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val vpnLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            NetPulseVpnService.start(context)
            viewModel.notify("تم تشغيل NetPulse VPN + Proxy بنجاح")
        } else {
            viewModel.notify("تم رفض إذن VPN — يمكنك استخدام وضع بروكسي LAN بدلاً منه")
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* non-blocking */ }

    fun requestStartVpn() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val prep = VpnService.prepare(context)
        if (prep != null) {
            vpnLauncher.launch(prep)
        } else {
            NetPulseVpnService.start(context)
            viewModel.notify("تم تشغيل NetPulse VPN + Proxy بنجاح")
        }
    }

    fun requestStartLanProxy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.startLanProxy(context)
    }

    val currentFlow = selectedFlow
    if (currentFlow != null) {
        FlowDetailScreen(
            flow = currentFlow,
            onBack = viewModel::closeFlowDetail,
            onSendToRepeater = viewModel::sendFlowToRepeater,
            onCreateMock = viewModel::createQuickMockFromFlow,
            onToggleBookmark = viewModel::toggleBookmark,
            onSaveNotes = viewModel::updateFlowNotes,
            onDelete = viewModel::deleteFlow,
            onCopied = viewModel::notify
        )
        return
    }

    val activeSessionName = sessions.firstOrNull { it.id == activeSessionId }?.name ?: "الجلسة الرئيسية"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NAV_ITEMS.forEach { item ->
                            val selected = activeTab == item.index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectNavTab(item.index) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    if (item.index == 1 && pendingIntercepts.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${pendingIntercepts.size}") } }) {
                                            Icon(
                                                if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(item.labelRes), maxLines = 1) }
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
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        NAV_ITEMS.forEach { item ->
                            val selected = activeTab == item.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectNavTab(item.index) },
                                icon = {
                                    if (item.index == 1 && pendingIntercepts.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${pendingIntercepts.size}") } }) {
                                            Icon(
                                                if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(item.labelRes)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        0 -> CaptureScreen(
                            telemetry = telemetry,
                            isVpnActive = isVpnActive,
                            pendingInterceptCount = pendingIntercepts.size,
                            flows = filteredFlows,
                            totalFlowsInSession = rawFlows.size,
                            filters = filters,
                            isRunningSelfTest = isRunningSelfTest,
                            activeSessionName = activeSessionName,
                            filterAllApps = prefs.filterAllApps,
                            selectedAppCount = prefs.selectedAppPackages.size,
                            onStartVpn = ::requestStartVpn,
                            onStartLanProxy = ::requestStartLanProxy,
                            onStopAll = { viewModel.stopAllCapture(context) },
                            onRunSelfTest = { viewModel.runSelfTest(context) },
                            onUpdateFilters = viewModel::updateFilters,
                            onResetFilters = viewModel::resetFilters,
                            onOpenFlow = viewModel::openFlowDetail,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onClearSession = viewModel::clearActiveSessionFlows,
                            onExportHar = { viewModel.exportActiveSessionHar(context) },
                            onJumpToIntercept = { viewModel.selectNavTab(1) },
                            onCopied = viewModel::notify
                        )

                        1 -> InterceptScreen(
                            pending = pendingIntercepts,
                            rewriteRules = rewriteRules,
                            breakpointRules = breakpointRules,
                            breakpointsMasterEnabled = prefs.breakpointsMasterEnabled,
                            rewriteMasterEnabled = prefs.rewriteMasterEnabled,
                            sslBypassHosts = prefs.sslBypassHosts,
                            onToggleBreakpointsMaster = viewModel::updateBreakpointsMaster,
                            onToggleRewriteMaster = viewModel::updateRewriteMaster,
                            onResolveIntercept = viewModel::resolveIntercept,
                            onForwardAll = viewModel::forwardAllIntercepts,
                            onDropAll = viewModel::dropAllIntercepts,
                            onSaveRewriteRule = viewModel::saveRewriteRule,
                            onToggleRewriteRule = viewModel::setRewriteRuleEnabled,
                            onDeleteRewriteRule = viewModel::deleteRewriteRule,
                            onSaveBreakpointRule = viewModel::saveBreakpointRule,
                            onToggleBreakpointRule = viewModel::setBreakpointRuleEnabled,
                            onDeleteBreakpointRule = viewModel::deleteBreakpointRule,
                            onSaveBypassHosts = viewModel::updateSslBypassHosts
                        )

                        2 -> RepeaterScreen(
                            tabs = repeaterTabs,
                            activeTabId = activeRepeaterTabId,
                            isSending = isSendingRepeater,
                            onSelectTab = viewModel::selectRepeaterTab,
                            onCreateTab = { viewModel.createRepeaterTab() },
                            onSaveTab = viewModel::saveRepeaterTab,
                            onDeleteTab = viewModel::deleteRepeaterTab,
                            onExecute = viewModel::executeRepeater,
                            onCopied = viewModel::notify
                        )

                        3 -> ToolsScreen(
                            sessions = sessions,
                            activeSessionId = activeSessionId,
                            installedApps = installedApps,
                            appsLoading = appsLoading,
                            filterAllApps = prefs.filterAllApps,
                            selectedAppPackages = prefs.selectedAppPackages,
                            onCreateSession = viewModel::createSession,
                            onSwitchSession = viewModel::switchSession,
                            onDeleteSession = viewModel::deleteSession,
                            onExportHar = { viewModel.exportActiveSessionHar(context) },
                            onLoadApps = viewModel::loadInstalledApps,
                            onUpdateAppFilter = viewModel::updateAppFilter,
                            onCopied = viewModel::notify
                        )

                        4 -> SettingsScreen(
                            prefs = prefs,
                            caInfo = caInfo,
                            onInstallCa = {
                                runCatching { context.startActivity(app.ca.buildInstallCertIntent()) }
                                    .onFailure { viewModel.notify("تعذر فتح مثبّت الشهادات — جرّب زر المشاركة") }
                            },
                            onShareCa = {
                                runCatching {
                                    context.startActivity(Intent.createChooser(app.ca.buildShareCertIntent(), "مشاركة شهادة NetPulse CA"))
                                }.onFailure { viewModel.notify("تعذر مشاركة ملف الشهادة") }
                            },
                            onRegenerateCa = viewModel::regenerateCa,
                            onSavePort = viewModel::updateProxyPort,
                            onToggleSslDecrypt = viewModel::updateSslDecryption,
                            onToggleBlockQuic = viewModel::updateBlockQuic,
                            onToggleCaptureDns = viewModel::updateCaptureDns,
                            onToggleCaptureSni = viewModel::updateCaptureSni,
                            onToggleDarkTheme = viewModel::updateDarkTheme,
                            onClearAllFlows = viewModel::clearAllFlows,
                            onCopied = viewModel::notify
                        )
                    }
                }
            }
        }
    }
}
