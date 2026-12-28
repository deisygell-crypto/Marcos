package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.CenterAlignedTopAppBar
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moodapk.ui.MoodApkViewModel
import com.example.moodapk.ui.screens.AccountScreen
import com.example.moodapk.ui.screens.BuildScreen
import com.example.moodapk.ui.screens.HistoryScreen
import com.example.moodapk.ui.screens.LiveBuildScreen
import com.example.moodapk.ui.screens.ReposScreen
import com.example.ui.theme.ForgeBg
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmerald
import com.example.ui.theme.ForgeEmeraldSoft
import com.example.ui.theme.ForgeSurface
import com.example.ui.theme.ForgeTextSecondary
import com.example.ui.theme.MoodApkTheme

enum class BuilderTab(
    val route: String,
    val labelAr: String,
    val titleAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    BUILD("build", "بناء", "صانع تطبيقات • بناء APK", Icons.Filled.Build, Icons.Outlined.Build),
    LIVE("live", "المباشر", "متابعة البناء على GitHub", Icons.Filled.Terminal, Icons.Outlined.Terminal),
    HISTORY("history", "التطبيقات", "ملفات APK والمشاريع", Icons.Filled.Android, Icons.Outlined.Android),
    REPOS("repos", "المستودعات", "مستودعات GitHub", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    ACCOUNT("account", "الحساب", "حساب GitHub والإعدادات", Icons.Filled.ManageAccounts, Icons.Outlined.ManageAccounts)
}

class MainActivity : ComponentActivity() {
    private val viewModel: MoodApkViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MoodApkTheme {
                    MoodApkRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoodApkRoot(viewModel: MoodApkViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(BuilderTab.BUILD) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tokenInput by viewModel.tokenInput.collectAsStateWithLifecycle()
    val isVerifyingToken by viewModel.isVerifyingToken.collectAsStateWithLifecycle()
    val userRepos by viewModel.userRepos.collectAsStateWithLifecycle()
    val isLoadingRepos by viewModel.isLoadingRepos.collectAsStateWithLifecycle()

    val inspection by viewModel.inspection.collectAsStateWithLifecycle()
    val isInspecting by viewModel.isInspecting.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val appName by viewModel.appName.collectAsStateWithLifecycle()
    val packageName by viewModel.packageName.collectAsStateWithLifecycle()
    val versionName by viewModel.versionName.collectAsStateWithLifecycle()
    val repoName by viewModel.repoName.collectAsStateWithLifecycle()
    val isPrivateRepo by viewModel.isPrivateRepo.collectAsStateWithLifecycle()
    val minSdk by viewModel.minSdk.collectAsStateWithLifecycle()
    val universalAbis by viewModel.universalAbis.collectAsStateWithLifecycle()
    val selectedPermissions by viewModel.selectedPermissions.collectAsStateWithLifecycle()
    val customIconBytes by viewModel.customIconBytes.collectAsStateWithLifecycle()
    val customIconLabel by viewModel.customIconLabel.collectAsStateWithLifecycle()
    val isStartingBuild by viewModel.isStartingBuild.collectAsStateWithLifecycle()
    val live by viewModel.live.collectAsStateWithLifecycle()

    val githubConnected = settings.githubToken.isNotBlank() && settings.githubUsername.isNotBlank()

    fun openSafeUrl(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull() ?: return
        val scheme = uri.scheme?.lowercase()
        if (scheme == "https" || scheme == "http") {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        }
    }

    BackHandler(enabled = currentTab != BuilderTab.BUILD) {
        currentTab = BuilderTab.BUILD
    }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(Unit) {
        viewModel.openLiveTabEvent.collect { currentTab = BuilderTab.LIVE }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = ForgeBg,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = Color(0xFF1A243A),
                        contentColor = Color.White,
                        actionColor = ForgeCyan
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
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = ForgeBg)
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ForgeSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        BuilderTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelAr
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ForgeEmerald,
                                    selectedTextColor = ForgeEmerald,
                                    indicatorColor = ForgeEmeraldSoft,
                                    unselectedIconColor = ForgeTextSecondary,
                                    unselectedTextColor = ForgeTextSecondary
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
                    NavigationRail(containerColor = ForgeSurface) {
                        BuilderTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelAr
                                    )
                                },
                                label = { Text(tab.labelAr) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ForgeEmerald,
                                    selectedTextColor = ForgeEmerald,
                                    indicatorColor = ForgeEmeraldSoft,
                                    unselectedIconColor = ForgeTextSecondary,
                                    unselectedTextColor = ForgeTextSecondary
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
                            BuilderTab.BUILD -> BuildScreen(
                                githubConnected = githubConnected,
                                githubUsername = settings.githubUsername,
                                inspection = inspection,
                                isInspecting = isInspecting,
                                selectedLanguage = selectedLanguage,
                                appName = appName,
                                packageName = packageName,
                                versionName = versionName,
                                repoName = repoName,
                                isPrivateRepo = isPrivateRepo,
                                minSdk = minSdk,
                                universalAbis = universalAbis,
                                selectedPermissions = selectedPermissions,
                                customIconBytes = customIconBytes,
                                customIconLabel = customIconLabel,
                                isStartingBuild = isStartingBuild,
                                onZipPicked = viewModel::onZipSelected,
                                onPickStarter = viewModel::loadStarter,
                                onClearProject = viewModel::clearInspection,
                                onLanguageChange = viewModel::onLanguageChange,
                                onAppNameChange = viewModel::onAppNameChange,
                                onPackageNameChange = viewModel::onPackageNameChange,
                                onVersionNameChange = viewModel::onVersionNameChange,
                                onRepoNameChange = viewModel::onRepoNameChange,
                                onPrivateToggle = viewModel::onPrivateToggle,
                                onMinSdkChange = viewModel::onMinSdkChange,
                                onUniversalAbisToggle = viewModel::onUniversalAbisToggle,
                                onTogglePermission = viewModel::togglePermission,
                                onIconPicked = viewModel::onIconSelected,
                                onClearIcon = viewModel::clearIcon,
                                onStartBuild = viewModel::startNewBuild,
                                onOpenAccount = { currentTab = BuilderTab.ACCOUNT }
                            )

                            BuilderTab.LIVE -> LiveBuildScreen(
                                live = live,
                                onRefresh = viewModel::refreshActiveRunNow,
                                onRetry = viewModel::retryActiveBuild,
                                onFetchLogs = viewModel::fetchActiveJobLogs,
                                onDownloadApk = viewModel::downloadArtifactForActive,
                                onSaveToDownloads = viewModel::saveApkToDownloads,
                                onShareApk = { rec ->
                                    viewModel.buildShareApkIntent(rec)?.let { intent ->
                                        context.startActivity(Intent.createChooser(intent, "مشاركة ملف APK"))
                                    }
                                },
                                onOpenUrl = ::openSafeUrl,
                                onStartNewBuildTab = { currentTab = BuilderTab.BUILD }
                            )

                            BuilderTab.HISTORY -> HistoryScreen(
                                records = settings.buildHistory,
                                onMonitor = viewModel::monitorRecord,
                                onSaveToDownloads = viewModel::saveApkToDownloads,
                                onShareApk = { rec ->
                                    viewModel.buildShareApkIntent(rec)?.let { intent ->
                                        context.startActivity(Intent.createChooser(intent, "مشاركة ملف APK"))
                                    }
                                },
                                onOpenUrl = ::openSafeUrl,
                                onDelete = viewModel::deleteBuildRecord
                            )

                            BuilderTab.REPOS -> ReposScreen(
                                githubConnected = githubConnected,
                                repos = userRepos,
                                isLoading = isLoadingRepos,
                                onRefresh = viewModel::loadUserRepos,
                                onRebuildRepo = viewModel::rebuildExistingRepo,
                                onOpenUrl = ::openSafeUrl,
                                onOpenAccount = { currentTab = BuilderTab.ACCOUNT }
                            )

                            BuilderTab.ACCOUNT -> AccountScreen(
                                settings = settings,
                                tokenInput = tokenInput,
                                isVerifying = isVerifyingToken,
                                onTokenChange = viewModel::onTokenChange,
                                onVerifyAndSave = viewModel::verifyAndSaveToken,
                                onDisconnect = viewModel::disconnectGitHub,
                                onOpenUrl = ::openSafeUrl
                            )
                        }
                    }
                }
            }
        }
    }
}
