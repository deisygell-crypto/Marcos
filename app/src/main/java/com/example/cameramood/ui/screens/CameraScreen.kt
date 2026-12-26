package com.example.cameramood.ui.screens

import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import com.example.cameramood.data.CameraSettings
import com.example.cameramood.engine.BeautyParams
import com.example.cameramood.engine.BokehEngineStatus
import com.example.cameramood.engine.CameraMoodEngine
import com.example.cameramood.engine.StabilityTelemetry
import android.graphics.Bitmap
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Vibration
import com.example.cameramood.model.AspectRatioOption
import com.example.cameramood.model.BokehStyle
import com.example.cameramood.model.CameraMode
import com.example.cameramood.model.CapturedPhoto
import com.example.cameramood.model.FlashModeOption
import com.example.cameramood.model.FocalPreset
import com.example.cameramood.model.HardwareCapabilities
import com.example.cameramood.model.MoodProfile
import com.example.cameramood.model.ProControlsState
import com.example.cameramood.model.VIVO_IPHONE_FOCAL_PRESETS
import com.example.cameramood.ui.components.CompositionGridOverlay
import com.example.cameramood.ui.components.FocusReticleOverlay
import com.example.cameramood.ui.components.LiveSpiritLevel
import com.example.cameramood.ui.components.OpticsBadge
import com.example.cameramood.ui.components.ShutterButton
import com.example.ui.theme.MonoOpticsFamily
import com.example.ui.theme.MoodGold
import com.example.ui.theme.MoodObsidian
import com.example.ui.theme.MoodZeissBlue
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun CameraScreen(
    engine: CameraMoodEngine,
    settings: CameraSettings,
    mode: CameraMode,
    mood: MoodProfile,
    flashMode: FlashModeOption,
    aspectRatio: AspectRatioOption,
    timerSeconds: Int,
    countdownRemaining: Int,
    isFront: Boolean,
    selectedFocal: FocalPreset,
    currentZoom: Float,
    apertureF: Float,
    bokehStyle: BokehStyle,
    studioLight: Boolean,
    focusBackground: Boolean,
    autoColorEnabled: Boolean,
    stabilizationEnabled: Boolean,
    bokehStatus: BokehEngineStatus,
    stabilityTelemetry: StabilityTelemetry,
    beauty: BeautyParams,
    livePreviewBitmap: Bitmap?,
    pro: ProControlsState,
    capabilities: HardwareCapabilities,
    isCapturing: Boolean,
    captureFlashTrigger: Long,
    latestPhoto: CapturedPhoto?,
    onSetMode: (CameraMode) -> Unit,
    onSetMood: (MoodProfile) -> Unit,
    onCycleFlash: () -> Unit,
    onCycleAspect: () -> Unit,
    onCycleTimer: () -> Unit,
    onFlipCamera: () -> Unit,
    onSelectFocal: (FocalPreset) -> Unit,
    onZoomChanged: (Float) -> Unit,
    onSetAperture: (Float) -> Unit,
    onSetBokehStyle: (BokehStyle) -> Unit,
    onToggleStudioLight: () -> Unit,
    onToggleFocusBackground: () -> Unit,
    onToggleAutoColor: () -> Unit,
    onToggleStabilization: () -> Unit,
    onUpdateBeauty: ((BeautyParams) -> BeautyParams) -> Unit,
    onUpdatePro: ((ProControlsState) -> ProControlsState) -> Unit,
    onCapabilitiesUpdated: (HardwareCapabilities) -> Unit,
    onCapture: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    formatShutter: (Long) -> String
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    var cameraReady by remember { mutableStateOf(false) }
    var showMoodStrip by remember { mutableStateOf(false) }
    var showBeautyPanel by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var showFlashOverlay by remember { mutableStateOf(false) }
    var targetZoom by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(Unit) {
        cameraReady = engine.ensureInitialized()
    }

    LaunchedEffect(
        cameraReady, isFront, mode, aspectRatio, settings.preferHardwareExtensions, stabilizationEnabled,
        pro.manualEnabled, pro.iso, pro.shutterNs, pro.autoWhiteBalance, pro.kelvin
    ) {
        if (cameraReady) {
            val caps = engine.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = previewView,
                isFront = isFront,
                mode = mode,
                aspect = aspectRatio,
                flashMode = flashMode,
                preferHwExtensions = settings.preferHardwareExtensions,
                stabilizationEnabled = stabilizationEnabled,
                pro = pro,
                onZoomChanged = onZoomChanged
            )
            onCapabilitiesUpdated(caps)
        }
    }

    DisposableEffect(Unit) {
        onDispose { engine.unbind() }
    }

    LaunchedEffect(captureFlashTrigger) {
        if (captureFlashTrigger > 0L) {
            showFlashOverlay = true
            delay(110)
            showFlashOverlay = false
        }
    }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(4200)
            focusPoint = null
        }
    }

    val flashAlpha by animateFloatAsState(if (showFlashOverlay) 0.72f else 0f, label = "shutter_flash")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoodObsidian),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Flagship Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCycleFlash, modifier = Modifier.testTag("cam_flash_button")) {
                    Icon(
                        imageVector = when (flashMode) {
                            FlashModeOption.OFF -> Icons.Outlined.FlashOff
                            FlashModeOption.AUTO -> Icons.Outlined.FlashAuto
                            FlashModeOption.ON -> Icons.Outlined.FlashOn
                        },
                        contentDescription = "الفلاش",
                        tint = if (flashMode == FlashModeOption.OFF) Color.White.copy(alpha = 0.75f) else MoodGold
                    )
                }
                IconButton(onClick = onCycleTimer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = "المؤقت",
                            tint = if (timerSeconds > 0) MoodGold else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp)
                        )
                        if (timerSeconds > 0) {
                            Text(
                                "${timerSeconds}s",
                                color = MoodGold,
                                fontSize = 10.sp,
                                fontFamily = MonoOpticsFamily
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCycleAspect)
                        .testTag("cam_aspect_button"),
                    color = Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = aspectRatio.label,
                            color = Color.White,
                            fontFamily = MonoOpticsFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            showBeautyPanel = !showBeautyPanel
                            if (showBeautyPanel) showMoodStrip = false
                        }
                        .testTag("cam_beauty_toggle"),
                    color = if (showBeautyPanel || beauty.isActive) MoodZeissBlue.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, if (showBeautyPanel || beauty.isActive) MoodZeissBlue else Color.White.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.FaceRetouchingNatural, contentDescription = "تجميل", tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("تجميل", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            showMoodStrip = !showMoodStrip
                            if (showMoodStrip) showBeautyPanel = false
                        }
                        .testTag("cam_mood_toggle"),
                    color = if (showMoodStrip) MoodGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, if (showMoodStrip) MoodGold else Color.White.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MoodGold, modifier = Modifier.size(15.dp))
                        Text(mood.labelAr, color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("cam_settings_button")) {
                    Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات", tint = Color.White.copy(alpha = 0.9f))
                }
            }
        }

        // Real Controls & Optical Status Strip (Auto Color + Stabilization + Optics)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Strong Real Auto Color Toggle
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleAutoColor)
                    .testTag("cam_auto_color_button"),
                color = if (autoColorEnabled) MoodGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, if (autoColorEnabled) MoodGold else Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Outlined.AutoFixHigh,
                        contentDescription = "ضبط الألوان التلقائي",
                        tint = if (autoColorEnabled) MoodGold else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (autoColorEnabled) "ضبط تلقائي" else "يدوي",
                        color = if (autoColorEnabled) MoodGold else Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Real Hardware + Sensor Stabilization Toggle
            val steadyColor = if (stabilityTelemetry.isSteady) Color(0xFF22C55E) else Color(0xFFF59E0B)
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleStabilization)
                    .testTag("cam_stabilize_button"),
                color = if (stabilizationEnabled) steadyColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, if (stabilizationEnabled) steadyColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Outlined.Vibration,
                        contentDescription = "تثبيت الاهتزاز",
                        tint = if (stabilizationEnabled) steadyColor else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when {
                            !stabilizationEnabled -> "تثبيت: إيقاف"
                            !stabilityTelemetry.hasHardwareSensor -> "تثبيت مفعّل"
                            stabilityTelemetry.isSteady -> "تثبيت: ثابت"
                            else -> "تثبيت: اهتزاز"
                        },
                        color = if (stabilizationEnabled) Color.White else Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OpticsBadge("MOOD • ${mood.brandTag}", active = true)
                    if (capabilities.supportsOis) {
                        OpticsBadge("OIS", active = stabilizationEnabled)
                    }
                    if (capabilities.supportsHardwareHdr || mode == CameraMode.HDR) {
                        OpticsBadge("HDR", active = mode == CameraMode.HDR)
                    }
                    if (mode == CameraMode.PORTRAIT) {
                        OpticsBadge("f/${"%.1f".format(Locale.US, apertureF)}", active = true)
                    }
                    if (mode == CameraMode.NIGHT) {
                        OpticsBadge(if (capabilities.supportsHardwareNight) "HW NIGHT" else "BURST×3", active = true)
                    }
                    Text(
                        text = "${"%.1f".format(Locale.US, currentZoom)}×",
                        color = MoodGold,
                        fontFamily = MonoOpticsFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // Live Optical Viewfinder
        val vfAspect = when (aspectRatio) {
            AspectRatioOption.RATIO_16_9 -> 9f / 16f
            AspectRatioOption.RATIO_1_1 -> 1f
            AspectRatioOption.RATIO_4_3 -> 3f / 4f
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(vfAspect.coerceIn(0.56f, 1f), matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0A0C12))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            focusPoint = offset.x to offset.y
                            engine.focusAt(previewView, offset.x, offset.y)
                        }
                    }
                    .pointerInput(capabilities.minZoom, capabilities.maxZoom) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) {
                                targetZoom = (currentZoom * zoom).coerceIn(capabilities.minZoom, capabilities.maxZoom)
                                engine.setZoomRatio(targetZoom)
                            }
                        }
                    }
            ) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                // REAL-TIME processed camera frame (Live Bokeh + Live Beauty + Live Color Mood!)
                if (livePreviewBitmap != null) {
                    Image(
                        bitmap = livePreviewBitmap.asImageBitmap(),
                        contentDescription = "معاينة حية معالجة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF22C55E))
                            )
                            Text("معاينة حية", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Honest real-time portrait segmentation status pill
                if (mode == CameraMode.PORTRAIT && bokehStatus != BokehEngineStatus.SUBJECT_READY) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, MoodGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = if (bokehStatus == BokehEngineStatus.NO_SUBJECT_FOUND) {
                                "وجّه الكاميرا نحو عنصر أو شخص لعزله"
                            } else {
                                "جاري تفعيل محرك عزل العناصر الذكي..."
                            },
                            color = MoodGold,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                CompositionGridOverlay(gridMode = settings.gridMode)

                if (settings.showLevel) {
                    LiveSpiritLevel(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 48.dp)
                    )
                }

                focusPoint?.let { (fx, fy) ->
                    FocusReticleOverlay(
                        x = fx,
                        y = fy,
                        evBias = pro.evBias,
                        onEvChange = { ev -> onUpdatePro { it.copy(evBias = ev) } }
                    )
                }

                if (countdownRemaining > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$countdownRemaining",
                            color = MoodGold,
                            fontSize = 84.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = MonoOpticsFamily
                        )
                    }
                }

                // Crisp shutter blink overlay
                if (flashAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(flashAlpha)
                            .background(Color.White)
                    )
                }
            }
        }

        // Expandable Mood Styles Strip (iPhone Photographic Styles + Vivo Zeiss Looks)
        AnimatedVisibility(visible = showMoodStrip) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoodProfile.entries.forEach { profile ->
                    val selected = profile == mood
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSetMood(profile) },
                        color = if (selected) MoodGold.copy(alpha = 0.2f) else Color(0xFF141822),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MoodGold else Color.White.copy(alpha = 0.14f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(profile.previewColor)
                            )
                            Column {
                                Text(
                                    profile.labelAr,
                                    color = if (selected) MoodGold else Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    profile.brandTag,
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontFamily = MonoOpticsFamily,
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Beauty & Skin Smoothing Drawer
        AnimatedVisibility(visible = showBeautyPanel) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                color = Color(0xFF10141E),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, MoodZeissBlue.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LiveBeautySlider("تنعيم البشرة", beauty.smooth) { v -> onUpdateBeauty { it.copy(smooth = v) } }
                    LiveBeautySlider("إشراقة الوجه", beauty.radiance) { v -> onUpdateBeauty { it.copy(radiance = v) } }
                    LiveBeautySlider("توحيد اللون", beauty.evenTone) { v -> onUpdateBeauty { it.copy(evenTone = v) } }
                    LiveBeautySlider("وضوح العين والشعر", beauty.clarity) { v -> onUpdateBeauty { it.copy(clarity = v) } }
                }
            }
        }

        // Contextual Portrait Aperture Panel (ALL updates live inside viewfinder!)
        AnimatedVisibility(visible = mode == CameraMode.PORTRAIT) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("قوة العزل المباشر (شخص أو عنصر)", color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.labelMedium)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "f/${"%.1f".format(Locale.US, apertureF)}",
                            color = MoodGold,
                            fontFamily = MonoOpticsFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                // Optical LTR scale: f/1.2 (strongest blur) -> f/16.0 (sharp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("f/1.2", color = MoodGold, fontFamily = MonoOpticsFamily, fontSize = 10.sp)
                        Slider(
                            value = apertureF,
                            onValueChange = onSetAperture,
                            valueRange = 1.2f..16f,
                            colors = SliderDefaults.colors(thumbColor = MoodGold, activeTrackColor = MoodGold),
                            modifier = Modifier.weight(1f).height(28.dp)
                        )
                        Text("f/16", color = Color.White.copy(alpha = 0.6f), fontFamily = MonoOpticsFamily, fontSize = 10.sp)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = studioLight,
                        onClick = onToggleStudioLight,
                        leadingIcon = { Icon(Icons.Outlined.LightMode, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("إضاءة استوديو", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoodGold.copy(alpha = 0.25f))
                    )
                    FilterChip(
                        selected = focusBackground,
                        onClick = onToggleFocusBackground,
                        leadingIcon = { Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(if (focusBackground) "تركيز: خلفية" else "تركيز: عنصر", fontSize = 11.sp) }
                    )
                    BokehStyle.entries.forEach { st ->
                        FilterChip(
                            selected = bokehStyle == st,
                            onClick = { onSetBokehStyle(st) },
                            label = { Text(st.labelAr, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoodZeissBlue.copy(alpha = 0.25f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Contextual Pro Manual Controls Panel
        AnimatedVisibility(visible = mode == CameraMode.PRO) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                color = Color(0xFF10141E),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text("ISO ${pro.iso}", color = MoodGold, fontFamily = MonoOpticsFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("S ${formatShutter(pro.shutterNs)}", color = Color.White, fontFamily = MonoOpticsFamily, fontSize = 11.sp)
                            Text(if (pro.autoWhiteBalance) "WB AUTO" else "${pro.kelvin}K", color = MoodZeissBlue, fontFamily = MonoOpticsFamily, fontSize = 11.sp)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ISO", color = Color.White.copy(alpha = 0.65f), fontFamily = MonoOpticsFamily, fontSize = 10.sp)
                        Slider(
                            value = pro.iso.toFloat(),
                            onValueChange = { v -> onUpdatePro { it.copy(manualEnabled = true, iso = v.toInt()) } },
                            valueRange = capabilities.isoMin.toFloat()..capabilities.isoMax.coerceAtMost(6400).toFloat(),
                            colors = SliderDefaults.colors(thumbColor = MoodGold, activeTrackColor = MoodGold),
                            modifier = Modifier.weight(1f).height(28.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("S  ", color = Color.White.copy(alpha = 0.65f), fontFamily = MonoOpticsFamily, fontSize = 10.sp)
                        Slider(
                            value = pro.shutterNs.toFloat(),
                            onValueChange = { v -> onUpdatePro { it.copy(manualEnabled = true, shutterNs = v.toLong()) } },
                            valueRange = capabilities.shutterMinNs.toFloat()..capabilities.shutterMaxNs.coerceAtMost(250_000_000L).toFloat(),
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
                            modifier = Modifier.weight(1f).height(28.dp)
                        )
                    }
                }
            }
        }

        // Precision Focal Length Selector (Vivo Ultra Pro + iPhone Pro Max style)
        if (!isFront) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            VIVO_IPHONE_FOCAL_PRESETS.forEach { preset ->
                                if (preset.zoomMultiplier < 1f && !capabilities.hasUltraWide) return@forEach
                                val selected = preset.mm == selectedFocal.mm
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) MoodGold else Color.Transparent)
                                        .clickable { onSelectFocal(preset) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset.label,
                                        color = if (selected) MoodObsidian else Color.White.copy(alpha = 0.85f),
                                        fontFamily = MonoOpticsFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Shooting Mode Carousel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)
        ) {
            CameraMode.entries.forEach { m ->
                val selected = m == mode
                Text(
                    text = m.labelAr,
                    color = if (selected) MoodGold else Color.White.copy(alpha = 0.6f),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSetMode(m) }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                )
            }
        }

        // Bottom Shutter Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Gallery / Latest Photo Thumbnail
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1A1E28))
                    .border(1.2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenGallery)
                    .testTag("cam_gallery_button"),
                contentAlignment = Alignment.Center
            ) {
                if (latestPhoto != null) {
                    Image(
                        painter = rememberAsyncImagePainter(model = latestPhoto.uri),
                        contentDescription = "آخر صورة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = "المعرض", tint = Color.White.copy(alpha = 0.8f))
                }
            }

            ShutterButton(
                isCapturing = isCapturing,
                isPortraitMode = mode == CameraMode.PORTRAIT,
                onClick = onCapture
            )

            // Flip Front / Back Camera
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1E28))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                    .clickable(onClick = onFlipCamera)
                    .testTag("cam_flip_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Cameraswitch,
                    contentDescription = "تبديل الكاميرا",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveBeautySlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(86.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = MoodZeissBlue, activeTrackColor = MoodZeissBlue),
            modifier = Modifier.weight(1f).height(26.dp)
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = "${(value * 100).toInt()}%",
                color = if (value > 0.02f) MoodGold else Color.White.copy(alpha = 0.5f),
                fontFamily = MonoOpticsFamily,
                fontSize = 10.sp,
                modifier = Modifier.width(30.dp)
            )
        }
    }
}
