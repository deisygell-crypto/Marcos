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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Mic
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.arabvoice.configureAppCheck
import com.example.arabvoice.data.AppTab
import com.example.arabvoice.data.ArabDialect
import com.example.arabvoice.data.AudioStorageAndShare
import com.example.arabvoice.data.VoiceCategory
import com.example.arabvoice.ui.StudioViewModel
import com.example.arabvoice.ui.screens.LibraryScreen
import com.example.arabvoice.ui.screens.StudioScreen
import com.example.arabvoice.ui.screens.VoicesScreen
import com.example.ui.theme.ArabVoiceTheme
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioEmeraldBright
import com.example.ui.theme.StudioEmeraldSoft
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioTeal
import com.example.ui.theme.StudioTextSecondary

class MainActivity : ComponentActivity() {
    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ArabVoiceTheme {
                    ArabVoiceRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArabVoiceRoot(viewModel: StudioViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.STUDIO) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val speakers by viewModel.speakers.collectAsStateWithLifecycle()
    val textInput by viewModel.textInput.collectAsStateWithLifecycle()
    val lastOriginalText by viewModel.lastOriginalText.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val generationStage by viewModel.generationStage.collectAsStateWithLifecycle()
    val generationError by viewModel.generationError.collectAsStateWithLifecycle()
    val isSyncingVoices by viewModel.isSyncingVoices.collectAsStateWithLifecycle()
    val previewingSpeakerId by viewModel.isPreviewingSpeakerId.collectAsStateWithLifecycle()
    val latestClip by viewModel.latestClip.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()

    val activeSpeaker = remember(settings, speakers) { viewModel.activeSpeaker() }
    val availableSpeakers = remember(settings, speakers) { viewModel.speakersForCurrentSelection() }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.onOutputFolderPicked(uri)
        }
    }

    val createAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/*")
    ) { uri ->
        if (uri != null) {
            viewModel.onCreateDocumentPicked(uri)
        }
    }

    BackHandler(enabled = currentTab != AppTab.STUDIO) {
        currentTab = AppTab.STUDIO
    }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(Unit) {
        viewModel.requestSaveDocumentFallback.collect { clip ->
            val ext = AudioStorageAndShare.extensionForMime(clip.mimeType, clip.filePath)
            val name = AudioStorageAndShare.buildSuggestedFileName(
                ArabDialect.fromId(clip.dialectId),
                VoiceCategory.fromId(clip.categoryId),
                ext
            )
            createAudioLauncher.launch(name)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = StudioBg,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = StudioSurfaceElevated,
                        contentColor = Color.White,
                        actionColor = StudioTeal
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
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = StudioBg)
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppTab.entries.forEach { tab ->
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
                                    selectedIconColor = StudioEmeraldBright,
                                    selectedTextColor = StudioEmeraldBright,
                                    indicatorColor = StudioEmeraldSoft,
                                    unselectedIconColor = StudioTextSecondary,
                                    unselectedTextColor = StudioTextSecondary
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
                    NavigationRail(containerColor = StudioSurface) {
                        AppTab.entries.forEach { tab ->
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
                                    selectedIconColor = StudioEmeraldBright,
                                    selectedTextColor = StudioEmeraldBright,
                                    indicatorColor = StudioEmeraldSoft,
                                    unselectedIconColor = StudioTextSecondary,
                                    unselectedTextColor = StudioTextSecondary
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
                            AppTab.STUDIO -> StudioScreen(
                                settings = settings,
                                activeSpeaker = activeSpeaker,
                                availableSpeakers = availableSpeakers,
                                textInput = textInput,
                                lastOriginalText = lastOriginalText,
                                aiState = aiState,
                                generationStage = generationStage,
                                generationError = generationError,
                                latestClip = latestClip,
                                playback = playback,
                                onSelectDialect = viewModel::selectDialect,
                                onSelectCategory = viewModel::selectCategory,
                                onSelectSpeaker = viewModel::selectSpeaker,
                                onSelectTone = viewModel::selectTone,
                                onToggleStudioEngine = viewModel::setPreferStudioAiVoice,
                                onToggleAutoRewrite = viewModel::setAutoDialectRewrite,
                                onTextChange = viewModel::onTextChange,
                                onFillMsaSample = viewModel::fillMsaSample,
                                onFillSample = viewModel::fillDialectSample,
                                onClearText = viewModel::clearText,
                                onRevertOriginal = viewModel::revertToOriginalText,
                                onRewriteAi = viewModel::rewriteWithAi,
                                onApplyAi = viewModel::applyAiRewrite,
                                onDismissAi = viewModel::dismissAiState,
                                onGenerateMp3 = viewModel::generateSpeech,
                                onDismissGenerationError = viewModel::dismissGenerationError,
                                onSpeedChange = viewModel::updateSpeed,
                                onPitchChange = viewModel::updatePitch,
                                onTogglePlay = viewModel::togglePlayClip,
                                onSeek = viewModel::seekTo,
                                onSendTelegram = viewModel::sendToTelegram,
                                onSaveMp3 = viewModel::saveClipToChosenFolder,
                                onPickFolder = { folderPickerLauncher.launch(null) },
                                onOpenVoicesTab = { currentTab = AppTab.VOICES }
                            )

                            AppTab.VOICES -> VoicesScreen(
                                settings = settings,
                                speakers = speakers,
                                activeSpeakerId = activeSpeaker.id,
                                isSyncing = isSyncingVoices,
                                previewingSpeakerId = previewingSpeakerId,
                                onSyncNutq = { viewModel.syncNutqVoices(silent = false) },
                                onSelectSpeaker = {
                                    viewModel.selectSpeaker(it)
                                    currentTab = AppTab.STUDIO
                                },
                                onPreviewSpeaker = viewModel::previewSpeaker,
                                onSaveElevenLabs = viewModel::saveAndSyncElevenLabs,
                                onSaveCustomServer = viewModel::saveCustomServer
                            )

                            AppTab.LIBRARY -> LibraryScreen(
                                settings = settings,
                                playback = playback,
                                onPickFolder = { folderPickerLauncher.launch(null) },
                                onTogglePlay = viewModel::togglePlayClip,
                                onReloadInStudio = {
                                    viewModel.loadClipIntoStudio(it)
                                    currentTab = AppTab.STUDIO
                                },
                                onSendTelegram = viewModel::sendToTelegram,
                                onSaveMp3 = viewModel::saveClipToChosenFolder,
                                onDelete = viewModel::deleteClip
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.STUDIO -> if (selected) Icons.Filled.Mic else Icons.Outlined.Mic
    AppTab.VOICES -> if (selected) Icons.Filled.GraphicEq else Icons.Outlined.GraphicEq
    AppTab.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
}
