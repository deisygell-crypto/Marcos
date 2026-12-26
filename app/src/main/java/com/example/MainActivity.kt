package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cameramood.ui.CameraViewModel
import com.example.cameramood.ui.screens.CameraScreen
import com.example.cameramood.ui.screens.DarkroomEditorScreen
import com.example.cameramood.ui.screens.GallerySheet
import com.example.cameramood.ui.screens.SettingsSheet
import com.example.ui.theme.CameraMoodTheme
import com.example.ui.theme.MoodCharcoal
import com.example.ui.theme.MoodGold
import com.example.ui.theme.MoodObsidian

class MainActivity : ComponentActivity() {
    private val viewModel: CameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CameraMoodTheme {
                    CameraMoodRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun CameraMoodRoot(viewModel: CameraViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromPhotoPicker(uri)
        }
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val mood by viewModel.mood.collectAsStateWithLifecycle()
    val flashMode by viewModel.flashMode.collectAsStateWithLifecycle()
    val aspectRatio by viewModel.aspectRatio.collectAsStateWithLifecycle()
    val timerSeconds by viewModel.timerSeconds.collectAsStateWithLifecycle()
    val countdownRemaining by viewModel.countdownRemaining.collectAsStateWithLifecycle()
    val isFront by viewModel.isFrontCamera.collectAsStateWithLifecycle()
    val selectedFocal by viewModel.selectedFocal.collectAsStateWithLifecycle()
    val currentZoom by viewModel.currentZoom.collectAsStateWithLifecycle()
    val apertureF by viewModel.apertureF.collectAsStateWithLifecycle()
    val bokehStyle by viewModel.bokehStyle.collectAsStateWithLifecycle()
    val studioLight by viewModel.studioLight.collectAsStateWithLifecycle()
    val focusBackground by viewModel.focusBackground.collectAsStateWithLifecycle()
    val autoColorEnabled by viewModel.autoColorEnabled.collectAsStateWithLifecycle()
    val stabilizationEnabled by viewModel.stabilizationEnabled.collectAsStateWithLifecycle()
    val bokehStatus by viewModel.bokehStatus.collectAsStateWithLifecycle()
    val stabilityTelemetry by viewModel.stabilityTelemetry.collectAsStateWithLifecycle()
    val beauty by viewModel.beauty.collectAsStateWithLifecycle()
    val livePreviewBitmap by viewModel.livePreviewBitmap.collectAsStateWithLifecycle()
    val pro by viewModel.pro.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val isCapturing by viewModel.isCapturing.collectAsStateWithLifecycle()
    val captureFlashTrigger by viewModel.captureFlashTrigger.collectAsStateWithLifecycle()
    val recentPhotos by viewModel.recentPhotos.collectAsStateWithLifecycle()
    val editorState by viewModel.editor.collectAsStateWithLifecycle()
    val showGallery by viewModel.showGallery.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MoodObsidian,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                editorState.baseBitmap != null || editorState.isProcessing && editorState.sourcePhoto != null -> {
                    DarkroomEditorScreen(
                        state = editorState,
                        onBack = viewModel::closeEditor,
                        onUpdateParams = viewModel::updateEditParams,
                        onShowBeforeChange = viewModel::setEditorShowBefore,
                        onSave = viewModel::saveEditedCopy,
                        onShare = {
                            viewModel.shareEditedPhoto { intent ->
                                runCatching { context.startActivity(Intent.createChooser(intent, "مشاركة الصورة")) }
                            }
                        }
                    )
                }

                !hasCameraPermission -> {
                    PermissionOnboarding(
                        onGrant = { permLauncher.launch(Manifest.permission.CAMERA) },
                        onOpenPicker = {
                            pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                }

                else -> {
                    CameraScreen(
                        engine = viewModel.engine,
                        settings = settings,
                        mode = mode,
                        mood = mood,
                        flashMode = flashMode,
                        aspectRatio = aspectRatio,
                        timerSeconds = timerSeconds,
                        countdownRemaining = countdownRemaining,
                        isFront = isFront,
                        selectedFocal = selectedFocal,
                        currentZoom = currentZoom,
                        apertureF = apertureF,
                        bokehStyle = bokehStyle,
                        studioLight = studioLight,
                        focusBackground = focusBackground,
                        autoColorEnabled = autoColorEnabled,
                        stabilizationEnabled = stabilizationEnabled,
                        bokehStatus = bokehStatus,
                        stabilityTelemetry = stabilityTelemetry,
                        beauty = beauty,
                        livePreviewBitmap = livePreviewBitmap,
                        pro = pro,
                        capabilities = capabilities,
                        isCapturing = isCapturing,
                        captureFlashTrigger = captureFlashTrigger,
                        latestPhoto = recentPhotos.firstOrNull(),
                        onSetMode = viewModel::setMode,
                        onSetMood = viewModel::setMood,
                        onCycleFlash = viewModel::cycleFlash,
                        onCycleAspect = viewModel::cycleAspectRatio,
                        onCycleTimer = viewModel::cycleTimer,
                        onFlipCamera = viewModel::toggleCameraFacing,
                        onSelectFocal = viewModel::selectFocal,
                        onZoomChanged = viewModel::updateZoomFromCamera,
                        onSetAperture = viewModel::setAperture,
                        onSetBokehStyle = viewModel::setBokehStyle,
                        onToggleStudioLight = viewModel::toggleStudioLight,
                        onToggleFocusBackground = viewModel::toggleFocusBackground,
                        onToggleAutoColor = viewModel::toggleAutoColor,
                        onToggleStabilization = viewModel::toggleStabilization,
                        onUpdateBeauty = viewModel::updateBeauty,
                        onUpdatePro = viewModel::updatePro,
                        onCapabilitiesUpdated = viewModel::updateCapabilities,
                        onCapture = viewModel::capturePhoto,
                        onOpenGallery = { viewModel.setShowGallery(true) },
                        onOpenSettings = { viewModel.setShowSettings(true) },
                        formatShutter = viewModel::formatShutter
                    )
                }
            }
        }
    }

    if (showGallery) {
        GallerySheet(
            photos = recentPhotos,
            onDismiss = { viewModel.setShowGallery(false) },
            onOpenPhoto = viewModel::openInEditor,
            onDeletePhoto = viewModel::deletePhoto,
            onImportFromPicker = {
                pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        )
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            capabilities = capabilities,
            onDismiss = { viewModel.setShowSettings(false) },
            onSetGridMode = viewModel::setGridMode,
            onSetShowLevel = viewModel::setShowLevel,
            onSetMirrorFront = viewModel::setMirrorFront,
            onSetExifFrameDefault = viewModel::setExifFrameDefault,
            onSetWatermarkTitle = viewModel::setWatermarkTitle,
            onSetPreferHwExt = viewModel::setPreferHwExt
        )
    }
}

@Composable
private fun PermissionOnboarding(
    onGrant: () -> Unit,
    onOpenPicker: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MoodObsidian)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MoodCharcoal,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_camera_mood_fg_1798286043949),
                    contentDescription = "شعار كاميرة مود",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Text(
                    text = stringResource(R.string.camera_permission_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.camera_permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onGrant,
                    colors = ButtonDefaults.buttonColors(containerColor = MoodGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("grant_camera_permission_button")
                ) {
                    Text(stringResource(R.string.camera_permission_button), fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onOpenPicker,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E2433), contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("أو افتح صورة للتعديل في غرفة التحميض")
                }
            }
        }
    }
}
