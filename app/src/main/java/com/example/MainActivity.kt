package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SmartToy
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moodvoice.model.ArabicVoiceCatalog
import com.example.moodvoice.ui.MoodVoiceViewModel
import com.example.moodvoice.ui.screens.BotControlScreen
import com.example.moodvoice.ui.screens.CustomPacksScreen
import com.example.moodvoice.ui.screens.LogsAndGuideScreen
import com.example.moodvoice.ui.screens.StudioTestScreen
import com.example.moodvoice.ui.screens.VoicesCatalogScreen
import com.example.ui.theme.MoodVoiceTheme
import com.example.ui.theme.VoiceCyan
import com.example.ui.theme.VoiceRose
import com.example.ui.theme.VoiceRoseSoft
import com.example.ui.theme.VoiceStudioBg
import com.example.ui.theme.VoiceSurface
import com.example.ui.theme.VoiceTextSecondary

enum class VoiceTab(
    val route: String,
    val labelAr: String,
    val titleAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    BOT("bot", "البوت", "مغير الاصوات • بوت تليجرام", Icons.Filled.SmartToy, Icons.Outlined.SmartToy),
    VOICES("voices", "الأصوات", "حزمة أصوات البنات العربية", Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
    PACKS("packs", "الحزم", "حزم الأصوات المخصّصة", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    STUDIO("studio", "التجربة", "استوديو تحويل النص لصوت", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq),
    LOGS("logs", "السجل", "السجل المباشر والدليل", Icons.Filled.Terminal, Icons.Outlined.Terminal)
}

class MainActivity : ComponentActivity() {
    private val viewModel: MoodVoiceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MoodVoiceTheme {
                    MoodVoiceRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoodVoiceRoot(viewModel: MoodVoiceViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(VoiceTab.BOT) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val runtime by viewModel.runtime.collectAsStateWithLifecycle()
    val tokenInput by viewModel.tokenInput.collectAsStateWithLifecycle()
    val elevenKeyInput by viewModel.elevenKeyInput.collectAsStateWithLifecycle()
    val isFetchingEleven by viewModel.isFetchingEleven.collectAsStateWithLifecycle()
    val isSyncingNutq by viewModel.isSyncingNutq.collectAsStateWithLifecycle()
    val isImportingPack by viewModel.isImportingPack.collectAsStateWithLifecycle()
    val cloningSampleId by viewModel.cloningSampleId.collectAsStateWithLifecycle()
    val isVerifying by viewModel.isVerifying.collectAsStateWithLifecycle()
    val selectedDialect by viewModel.selectedDialectFilter.collectAsStateWithLifecycle()
    val voiceSearchQuery by viewModel.voiceSearchQuery.collectAsStateWithLifecycle()
    val previewingVoiceId by viewModel.previewingVoiceId.collectAsStateWithLifecycle()
    val playingClipId by viewModel.playingClipId.collectAsStateWithLifecycle()
    val loadingVoiceId by viewModel.loadingVoiceId.collectAsStateWithLifecycle()
    val lastPreviewEngine by viewModel.lastPreviewEngine.collectAsStateWithLifecycle()
    val nutqQuota by viewModel.nutqQuota.collectAsStateWithLifecycle()
    val speedPercent by viewModel.speedPercent.collectAsStateWithLifecycle()
    val pitchHz by viewModel.pitchHz.collectAsStateWithLifecycle()
    val studioText by viewModel.studioText.collectAsStateWithLifecycle()
    val isGeneratingStudio by viewModel.isGeneratingStudio.collectAsStateWithLifecycle()
    val lastStudioFile by viewModel.lastStudioFile.collectAsStateWithLifecycle()
    val lastStudioEngine by viewModel.lastStudioEngine.collectAsStateWithLifecycle()
    val isPlayingStudio by viewModel.isPlayingStudio.collectAsStateWithLifecycle()

    val customServerVoices = remember(settings.customServer) { settings.customServer.parsedVoices() }

    fun hasNotifPermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

    var notifGranted by remember { mutableStateOf(hasNotifPermission()) }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    BackHandler(enabled = currentTab != VoiceTab.BOT) {
        currentTab = VoiceTab.BOT
    }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = VoiceStudioBg,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = Color(0xFF1F2740),
                        contentColor = Color.White,
                        actionColor = VoiceCyan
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
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = VoiceStudioBg
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = VoiceSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        VoiceTab.entries.forEach { tab ->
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
                                    selectedIconColor = VoiceRose,
                                    selectedTextColor = VoiceRose,
                                    indicatorColor = VoiceRoseSoft,
                                    unselectedIconColor = VoiceTextSecondary,
                                    unselectedTextColor = VoiceTextSecondary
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
                    NavigationRail(containerColor = VoiceSurface) {
                        VoiceTab.entries.forEach { tab ->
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
                                    selectedIconColor = VoiceRose,
                                    selectedTextColor = VoiceRose,
                                    indicatorColor = VoiceRoseSoft,
                                    unselectedIconColor = VoiceTextSecondary,
                                    unselectedTextColor = VoiceTextSecondary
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
                            .widthIn(max = 680.dp)
                    ) {
                        when (currentTab) {
                            VoiceTab.BOT -> BotControlScreen(
                                settings = settings,
                                runtime = runtime,
                                tokenInput = tokenInput,
                                isVerifying = isVerifying,
                                notifPermissionGranted = notifGranted,
                                onTokenChange = viewModel::onTokenChange,
                                onVerifyToken = viewModel::verifyToken,
                                onStartBot = {
                                    if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.startBot()
                                },
                                onStopBot = viewModel::stopBot,
                                onRequestNotifPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onOpenVoices = { currentTab = VoiceTab.VOICES },
                                onOpenPacks = { currentTab = VoiceTab.PACKS }
                            )

                            VoiceTab.VOICES -> VoicesCatalogScreen(
                                elevenVoices = settings.elevenVoices,
                                customServerVoices = customServerVoices,
                                syncedNutqVoices = settings.syncedNutqVoices,
                                isSyncingNutq = isSyncingNutq,
                                elevenKeyInput = elevenKeyInput,
                                isFetchingEleven = isFetchingEleven,
                                elevenConnected = settings.elevenLabsApiKey.isNotBlank() && settings.elevenVoices.isNotEmpty(),
                                selectedDialect = selectedDialect,
                                searchQuery = voiceSearchQuery,
                                defaultVoiceId = settings.defaultVoiceId,
                                previewingVoiceId = previewingVoiceId,
                                loadingVoiceId = loadingVoiceId,
                                lastPreviewEngine = lastPreviewEngine,
                                nutqQuotaText = nutqQuota?.let { "الحصة المجانية المتبقية الآن: ${it.remaining} من ${it.limit} مقطع كل ساعتين" }.orEmpty(),
                                onSyncNutqVoices = viewModel::syncNutqVoices,
                                onElevenKeyChange = viewModel::onElevenKeyChange,
                                onConnectEleven = viewModel::connectElevenLabs,
                                onDisconnectEleven = viewModel::disconnectElevenLabs,
                                onSelectDialect = viewModel::setDialectFilter,
                                onSearchChange = viewModel::onVoiceSearchChange,
                                onSelectDefault = viewModel::selectDefaultVoice,
                                onPreviewVoice = viewModel::previewVoice
                            )

                            VoiceTab.PACKS -> CustomPacksScreen(
                                packs = settings.customPacks,
                                voiceSamples = settings.voiceSamples,
                                customServer = settings.customServer,
                                elevenConnected = settings.elevenLabsApiKey.isNotBlank(),
                                isImporting = isImportingPack,
                                cloningSampleId = cloningSampleId,
                                playingClipId = playingClipId,
                                onCreatePack = viewModel::createCustomPack,
                                onDeletePack = viewModel::deleteCustomPack,
                                onImportClips = viewModel::importAudioClipsToPack,
                                onRenameClip = viewModel::renameClip,
                                onDeleteClip = viewModel::deleteClip,
                                onTogglePlayClip = viewModel::togglePlayCustomClip,
                                onShareClip = { clip ->
                                    viewModel.shareCustomClip(clip)?.let { shareIntent ->
                                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة المقطع الصوتي"))
                                    }
                                },
                                onImportVoiceSample = viewModel::importVoiceSample,
                                onCloneVoiceSample = viewModel::cloneVoiceSample,
                                onUseClonedVoice = viewModel::useClonedVoice,
                                onTogglePlaySample = viewModel::togglePlayVoiceSample,
                                onDeleteSample = viewModel::deleteVoiceSample,
                                onSaveCustomServer = viewModel::saveCustomServer
                            )

                            VoiceTab.STUDIO -> StudioTestScreen(
                                activeVoice = ArabicVoiceCatalog.findVoice(
                                    id = settings.defaultVoiceId,
                                    elevenVoices = settings.elevenVoices,
                                    customServerVoices = customServerVoices,
                                    syncedNutqVoices = settings.syncedNutqVoices
                                ),
                                elevenVoices = settings.elevenVoices,
                                customServerVoices = customServerVoices,
                                syncedNutqVoices = settings.syncedNutqVoices,
                                studioText = studioText,
                                isGenerating = isGeneratingStudio,
                                hasGeneratedFile = lastStudioFile != null,
                                lastEngineLabel = lastStudioEngine,
                                isPlaying = isPlayingStudio,
                                speedPercent = speedPercent,
                                pitchHz = pitchHz,
                                onSpeedChange = viewModel::onSpeedChange,
                                onPitchChange = viewModel::onPitchChange,
                                onTextChange = viewModel::onStudioTextChange,
                                onSelectVoice = viewModel::selectDefaultVoice,
                                onGenerateClick = viewModel::generateStudioVoice,
                                onTogglePlay = viewModel::togglePlayLastStudio,
                                onShareAudio = {
                                    viewModel.shareLastStudioAudio()?.let { shareIntent ->
                                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة البصمة الصوتية"))
                                    }
                                }
                            )

                            VoiceTab.LOGS -> LogsAndGuideScreen(
                                logs = runtime.logs,
                                onClearLogs = viewModel::clearLogs
                            )
                        }
                    }
                }
            }
        }
    }
}
