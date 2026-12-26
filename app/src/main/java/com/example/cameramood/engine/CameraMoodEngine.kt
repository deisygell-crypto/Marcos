package com.example.cameramood.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.cameramood.model.AspectRatioOption
import com.example.cameramood.model.CameraMode
import com.example.cameramood.model.FlashModeOption
import com.example.cameramood.model.HardwareCapabilities
import com.example.cameramood.model.ProControlsState
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Upgraded CameraX + Camera2 Pro Engine with REAL-TIME live frame analysis stream!
 * - Feeds RGBA frames directly into PortraitBokehEngine + BeautyRetouchEngine + ColorScienceEngine
 *   so users SEE exact bokeh blur, beauty smoothing & color mood LIVE before capturing!
 * - Keeps full-resolution MAXIMIZE_QUALITY ImageCapture for crisp saved photos.
 */
class CameraMoodEngine(private val context: Context) {
    private var provider: ProcessCameraProvider? = null
    private var extManager: ExtensionsManager? = null
    private var boundCamera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private val isProcessingLiveFrame = AtomicBoolean(false)

    @Volatile
    var liveFrameListener: ((Bitmap) -> Unit)? = null

    @Volatile
    var livePipelineEnabled: Boolean = false

    @Volatile
    private var currentIsFront: Boolean = false

    @Volatile
    private var currentMirrorFront: Boolean = true

    suspend fun ensureInitialized(): Boolean = runCatching {
        if (provider == null) {
            provider = awaitCameraProvider()
        }
        if (extManager == null && provider != null) {
            extManager = awaitExtensionsManager(provider!!)
        }
        provider != null
    }.getOrDefault(false)

    fun setLiveMirror(mirrorFront: Boolean) {
        currentMirrorFront = mirrorFront
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun probeCapabilities(isFront: Boolean): HardwareCapabilities {
        val p = provider ?: return HardwareCapabilities()
        val selector = if (isFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        val ext = extManager
        val hasBokeh = ext?.isExtensionAvailable(selector, ExtensionMode.BOKEH) ?: false
        val hasHdr = ext?.isExtensionAvailable(selector, ExtensionMode.HDR) ?: false
        val hasNight = ext?.isExtensionAvailable(selector, ExtensionMode.NIGHT) ?: false
        val hasRetouch = ext?.isExtensionAvailable(selector, ExtensionMode.FACE_RETOUCH) ?: false

        val cam = boundCamera
        val info = cam?.cameraInfo
        val zoomState = info?.zoomState?.value
        var isoMin = 50
        var isoMax = 3200
        var expMin = 100_000L
        var expMax = 250_000_000L
        var sensorName = ""

        var supportsOis = false
        var supportsEis = false

        if (info != null) {
            runCatching {
                val c2 = Camera2CameraInfo.from(info)
                val isoRange = c2.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                if (isoRange != null) {
                    isoMin = isoRange.lower
                    isoMax = isoRange.upper.coerceAtMost(12800)
                }
                val expRange = c2.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                if (expRange != null) {
                    expMin = expRange.lower.coerceAtLeast(100_000L)
                    expMax = expRange.upper.coerceAtMost(1_000_000_000L)
                }
                val oisModes = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                supportsOis = oisModes?.contains(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON) == true
                val eisModes = c2.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                supportsEis = eisModes?.contains(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON) == true
                sensorName = c2.cameraId
            }
        }

        val hasUltraWide = (zoomState?.minZoomRatio ?: 1f) < 0.85f
        val hasFront = runCatching { p.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(true)
        val hasFlash = info?.hasFlashUnit() ?: false

        return HardwareCapabilities(
            hasUltraWide = hasUltraWide,
            hasFrontCamera = hasFront,
            hasFlash = hasFlash,
            supportsHardwareBokeh = hasBokeh,
            supportsHardwareHdr = hasHdr,
            supportsHardwareNight = hasNight,
            supportsFaceRetouch = hasRetouch,
            supportsOis = supportsOis,
            supportsEis = supportsEis,
            minZoom = zoomState?.minZoomRatio ?: 1f,
            maxZoom = (zoomState?.maxZoomRatio ?: 8f).coerceAtMost(20f),
            isoMin = isoMin,
            isoMax = isoMax,
            shutterMinNs = expMin,
            shutterMaxNs = expMax,
            sensorName = sensorName
        )
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        isFront: Boolean,
        mode: CameraMode,
        aspect: AspectRatioOption,
        flashMode: FlashModeOption,
        preferHwExtensions: Boolean,
        stabilizationEnabled: Boolean = true,
        pro: ProControlsState,
        onZoomChanged: (Float) -> Unit
    ): HardwareCapabilities {
        val p = provider ?: return HardwareCapabilities()
        p.unbindAll()
        currentIsFront = isFront

        val baseSelector = if (isFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        val ext = extManager
        // Prefer our real-time software Portrait bokeh + beauty pipeline in Portrait mode so the
        // user can adjust f-stop & beauty LIVE before shooting!
        val targetExtension = when {
            !preferHwExtensions || pro.manualEnabled || mode == CameraMode.PORTRAIT -> ExtensionMode.NONE
            mode == CameraMode.HDR && ext?.isExtensionAvailable(baseSelector, ExtensionMode.HDR) == true -> ExtensionMode.HDR
            mode == CameraMode.NIGHT && ext?.isExtensionAvailable(baseSelector, ExtensionMode.NIGHT) == true -> ExtensionMode.NIGHT
            else -> ExtensionMode.NONE
        }

        val selector = if (targetExtension != ExtensionMode.NONE && ext != null) {
            ext.getExtensionEnabledCameraSelector(baseSelector, targetExtension)
        } else {
            baseSelector
        }

        val arStrategy = when (aspect) {
            AspectRatioOption.RATIO_16_9 -> AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
            else -> AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
        }
        val resSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(arStrategy)
            .build()

        val previewBuilder = Preview.Builder().setResolutionSelector(resSelector)
        val captureBuilder = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setResolutionSelector(resSelector)
            .setFlashMode(
                when (flashMode) {
                    FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
                    FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
                    FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
                }
            )

        if (targetExtension == ExtensionMode.NONE) {
            val prevC2 = Camera2Interop.Extender(previewBuilder)
            val capC2 = Camera2Interop.Extender(captureBuilder)

            val lensFacingTarget = if (isFront) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            var hwOis = false
            var hwEis = false
            var hwEdgeHq = false
            var hwNrHq = false
            runCatching {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val id = cm.cameraIdList.firstOrNull { cid ->
                    cm.getCameraCharacteristics(cid).get(CameraCharacteristics.LENS_FACING) == lensFacingTarget
                }
                if (id != null) {
                    val chars = cm.getCameraCharacteristics(id)
                    hwOis = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                        ?.contains(CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON) == true
                    hwEis = chars.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
                        ?.contains(CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON) == true
                    hwEdgeHq = chars.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)
                        ?.contains(CaptureRequest.EDGE_MODE_HIGH_QUALITY) == true
                    hwNrHq = chars.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
                        ?.contains(CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY) == true
                }
            }

            listOf(prevC2, capC2).forEach { ext2 ->
                if (hwOis) {
                    ext2.setCaptureRequestOption(
                        CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                        if (stabilizationEnabled) CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON else CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF
                    )
                }
                if (hwEis) {
                    ext2.setCaptureRequestOption(
                        CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                        if (stabilizationEnabled) CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_ON else CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
                    )
                }
                if (hwEdgeHq) {
                    ext2.setCaptureRequestOption(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY)
                }
                if (hwNrHq) {
                    ext2.setCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY)
                }
            }

            if (pro.manualEnabled) {
                listOf(prevC2, capC2).forEach { ext2 ->
                    ext2.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                    ext2.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, pro.iso)
                    ext2.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, pro.shutterNs)
                    if (pro.autoWhiteBalance) {
                        ext2.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_AUTO)
                    } else {
                        ext2.setCaptureRequestOption(
                            CaptureRequest.CONTROL_AWB_MODE,
                            when {
                                pro.kelvin < 3800 -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
                                pro.kelvin < 4600 -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
                                pro.kelvin < 5800 -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
                                else -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
                            }
                        )
                    }
                }
            }
        }

        val preview = previewBuilder.build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }
        val cap = captureBuilder.build()
        imageCapture = cap

        // Real-time RGBA ImageAnalysis stream for live Bokeh / Beauty / Mood viewfinder
        val analysisRes = ResolutionSelector.Builder()
            .setAspectRatioStrategy(arStrategy)
            .setResolutionStrategy(ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
            .build()
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(analysisRes)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()

        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
            handleLiveFrame(imageProxy)
        }

        val cam = runCatching {
            if (targetExtension == ExtensionMode.NONE) {
                p.bindToLifecycle(lifecycleOwner, selector, preview, cap, analysis)
            } else {
                p.bindToLifecycle(lifecycleOwner, selector, preview, cap)
            }
        }.getOrElse {
            runCatching {
                p.bindToLifecycle(lifecycleOwner, baseSelector, preview, cap, analysis)
            }.getOrElse {
                p.bindToLifecycle(lifecycleOwner, baseSelector, preview, cap)
            }
        }
        boundCamera = cam

        cam.cameraInfo.zoomState.observe(lifecycleOwner) { zs ->
            if (zs != null) onZoomChanged(zs.zoomRatio)
        }

        if (!pro.manualEnabled) {
            applyExposureBias(pro.evBias)
        }

        return probeCapabilities(isFront)
    }

    private fun handleLiveFrame(proxy: ImageProxy) {
        val listener = liveFrameListener
        if (!livePipelineEnabled || listener == null || !isProcessingLiveFrame.compareAndSet(false, true)) {
            proxy.close()
            return
        }
        try {
            val bmp = proxy.toBitmap()
            val rot = proxy.imageInfo.rotationDegrees
            val m = Matrix()
            if (rot != 0) m.postRotate(rot.toFloat())
            if (currentIsFront && currentMirrorFront) m.postScale(-1f, 1f)
            val oriented = if (m.isIdentity) bmp else {
                Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true).also {
                    if (it !== bmp) bmp.recycle()
                }
            }
            listener(oriented)
        } catch (_: Exception) {
            // Skip dropped frame safely
        } finally {
            proxy.close()
            isProcessingLiveFrame.set(false)
        }
    }

    fun setZoomRatio(ratio: Float) {
        val cam = boundCamera ?: return
        val zs = cam.cameraInfo.zoomState.value
        val clamped = if (zs != null) ratio.coerceIn(zs.minZoomRatio, zs.maxZoomRatio) else ratio.coerceAtLeast(1f)
        cam.cameraControl.setZoomRatio(clamped)
    }

    fun applyExposureBias(evBias: Float) {
        val cam = boundCamera ?: return
        val state = cam.cameraInfo.exposureState
        if (!state.isExposureCompensationSupported) return
        val step = state.exposureCompensationStep.toFloat().takeIf { it > 0f } ?: return
        val idx = (evBias / step).toInt().coerceIn(state.exposureCompensationRange.lower, state.exposureCompensationRange.upper)
        cam.cameraControl.setExposureCompensationIndex(idx)
    }

    fun focusAt(previewView: PreviewView, x: Float, y: Float) {
        val cam = boundCamera ?: return
        val factory = previewView.meteringPointFactory
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(4, TimeUnit.SECONDS)
            .build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    fun setFlashMode(mode: FlashModeOption) {
        imageCapture?.flashMode = when (mode) {
            FlashModeOption.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
        }
    }

    suspend fun takePhotoToFile(outputFile: File): File = suspendCancellableCoroutine { cont ->
        val cap = imageCapture
        if (cap == null) {
            cont.resumeWithException(IllegalStateException("الكاميرا غير جاهزة بعد"))
            return@suspendCancellableCoroutine
        }
        val opts = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        cap.takePicture(
            opts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    cont.resume(outputFile)
                }

                override fun onError(exception: ImageCaptureException) {
                    cont.resumeWithException(exception)
                }
            }
        )
    }

    fun unbind() {
        provider?.unbindAll()
        boundCamera = null
        imageCapture = null
    }

    private suspend fun awaitCameraProvider(): ProcessCameraProvider =
        suspendCancellableCoroutine { cont ->
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener(
                { runCatching { future.get() }.onSuccess { cont.resume(it) }.onFailure { cont.resumeWithException(it) } },
                ContextCompat.getMainExecutor(context)
            )
        }

    private suspend fun awaitExtensionsManager(p: ProcessCameraProvider): ExtensionsManager =
        suspendCancellableCoroutine { cont ->
            val future = ExtensionsManager.getInstanceAsync(context, p)
            future.addListener(
                { runCatching { future.get() }.onSuccess { cont.resume(it) }.onFailure { cont.resumeWithException(it) } },
                ContextCompat.getMainExecutor(context)
            )
        }
}
