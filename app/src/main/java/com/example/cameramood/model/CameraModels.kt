package com.example.cameramood.model

import android.net.Uri
import androidx.compose.ui.graphics.Color

enum class CameraMode(val labelAr: String, val tag: String) {
    PHOTO("صورة", "PHOTO"),
    PORTRAIT("بورتريه", "PORTRAIT"),
    NIGHT("ليلي", "NIGHT"),
    HDR("HDR", "HDR"),
    PRO("احترافي", "PRO"),
    STREET("شارع", "STREET")
}

enum class FlashModeOption(val labelAr: String) {
    OFF("مغلق"),
    AUTO("تلقائي"),
    ON("مفعّل")
}

enum class GridMode(val labelAr: String) {
    OFF("إيقاف"),
    THIRDS("التثليث 3×3"),
    GOLDEN("النسبة الذهبية")
}

enum class AspectRatioOption(val label: String, val ratioValue: Float) {
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_1_1("1:1", 1f)
}

enum class BokehStyle(val labelAr: String, val subtitle: String) {
    CREAMY("ناعم", "عزل iPhone الطبيعي"),
    BIOTAR("دائري", "طابع Biotar الكلاسيكي"),
    SONNAR("سينمائي", "طابع Sonnar الدافئ"),
    PLANAR("نظيف", "عزل Zeiss الحاد")
}

/**
 * Computational color science profiles fusing flagship iPhone Photographic Styles
 * and Vivo Ultra Pro natural / textured / monochrome optics.
 */
enum class MoodProfile(
    val id: String,
    val labelAr: String,
    val brandTag: String,
    val previewColor: Color,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,       // -1 cool .. +1 warm
    val shadowsLift: Float,  // -0.3 .. +0.3
    val highlightsPull: Float, // -0.3 .. +0.3
    val vibrance: Float,     // 0 .. +0.4
    val skinProtect: Boolean,
    val vignette: Float,
    val grain: Float
) {
    IPHONE_NATURAL(
        id = "iphone_natural",
        labelAr = "طبيعي",
        brandTag = "Pro Max",
        previewColor = Color(0xFFE2E8F0),
        contrast = 1.04f,
        saturation = 1.02f,
        warmth = 0.04f,
        shadowsLift = 0.07f,
        highlightsPull = -0.09f,
        vibrance = 0.06f,
        skinProtect = true,
        vignette = 0.04f,
        grain = 0f
    ),
    ZEISS_NATURAL(
        id = "zeiss_natural",
        labelAr = "بصري نقي",
        brandTag = "Ultra",
        previewColor = Color(0xFF38BDF8),
        contrast = 1.02f,
        saturation = 0.96f,
        warmth = -0.03f,
        shadowsLift = 0.05f,
        highlightsPull = -0.11f,
        vibrance = 0.04f,
        skinProtect = true,
        vignette = 0.05f,
        grain = 0f
    ),
    VIVO_TEXTURED(
        id = "vivo_textured",
        labelAr = "تباين غني",
        brandTag = "Ultra",
        previewColor = Color(0xFFF59E0B),
        contrast = 1.18f,
        saturation = 1.08f,
        warmth = 0.06f,
        shadowsLift = -0.06f,
        highlightsPull = -0.14f,
        vibrance = 0.10f,
        skinProtect = true,
        vignette = 0.24f,
        grain = 0.05f
    ),
    GOLDEN_GLOW(
        id = "golden_glow",
        labelAr = "ذهبي دافئ",
        brandTag = "Pro Max",
        previewColor = Color(0xFFFBBF24),
        contrast = 1.07f,
        saturation = 1.10f,
        warmth = 0.22f,
        shadowsLift = 0.09f,
        highlightsPull = -0.08f,
        vibrance = 0.14f,
        skinProtect = true,
        vignette = 0.10f,
        grain = 0.02f
    ),
    COOL_CRISP(
        id = "cool_crisp",
        labelAr = "بارد صافي",
        brandTag = "Pro Max",
        previewColor = Color(0xFF60A5FA),
        contrast = 1.09f,
        saturation = 0.98f,
        warmth = -0.18f,
        shadowsLift = 0.06f,
        highlightsPull = -0.10f,
        vibrance = 0.07f,
        skinProtect = true,
        vignette = 0.08f,
        grain = 0f
    ),
    VIVID_COLOR(
        id = "vivid_color",
        labelAr = "حيوي",
        brandTag = "Ultra",
        previewColor = Color(0xFF34D399),
        contrast = 1.11f,
        saturation = 1.24f,
        warmth = 0.05f,
        shadowsLift = 0.08f,
        highlightsPull = -0.12f,
        vibrance = 0.22f,
        skinProtect = true,
        vignette = 0.06f,
        grain = 0f
    ),
    CINEMA_FILM(
        id = "cinema_film",
        labelAr = "سينمائي",
        brandTag = "Film",
        previewColor = Color(0xFFFB923C),
        contrast = 1.14f,
        saturation = 0.92f,
        warmth = 0.12f,
        shadowsLift = 0.12f,
        highlightsPull = -0.16f,
        vibrance = 0.08f,
        skinProtect = true,
        vignette = 0.28f,
        grain = 0.11f
    ),
    MONO_CLASSIC(
        id = "mono_classic",
        labelAr = "أبيض وأسود",
        brandTag = "Street",
        previewColor = Color(0xFF94A3B8),
        contrast = 1.26f,
        saturation = 0f,
        warmth = 0f,
        shadowsLift = -0.04f,
        highlightsPull = -0.10f,
        vibrance = 0f,
        skinProtect = false,
        vignette = 0.26f,
        grain = 0.09f
    )
}

data class FocalPreset(
    val mm: Int,
    val label: String,
    val zoomMultiplier: Float,
    val subtitle: String
)

val VIVO_IPHONE_FOCAL_PRESETS = listOf(
    FocalPreset(14, "0.6×", 0.6f, "فائقة الاتساع"),
    FocalPreset(24, "24mm", 1.0f, "رئيسية"),
    FocalPreset(35, "35mm", 1.45f, "شارع"),
    FocalPreset(50, "50mm", 2.0f, "كلاسيكي"),
    FocalPreset(85, "85mm", 3.5f, "بورتريه"),
    FocalPreset(100, "100mm", 4.2f, "تقريب")
)

data class EditParams(
    val mood: MoodProfile = MoodProfile.IPHONE_NATURAL,
    val exposure: Float = 0f,      // -1.5 .. +1.5
    val brilliance: Float = 0f,    // -1 .. +1
    val contrast: Float = 0f,      // -1 .. +1
    val highlights: Float = 0f,    // -1 .. +1
    val shadows: Float = 0f,       // -1 .. +1
    val saturation: Float = 0f,    // -1 .. +1
    val warmth: Float = 0f,        // -1 .. +1
    val sharpness: Float = 0.15f,  // 0 .. +1
    val vignette: Float = 0f,      // 0 .. +1
    val grain: Float = 0f,         // 0 .. +1
    val autoTune: Boolean = false,
    val bokehEnabled: Boolean = false,
    val apertureF: Float = 2.0f,   // f/1.2 .. f/16
    val bokehStyle: BokehStyle = BokehStyle.CREAMY,
    val studioLight: Boolean = false,
    val focusBackground: Boolean = false,
    val beautySmooth: Float = 0f,
    val beautyRadiance: Float = 0f,
    val beautyEvenTone: Float = 0f,
    val beautyClarity: Float = 0f,
    val exifFrameEnabled: Boolean = false
)

data class ExifMetadata(
    val model: String = "Camera Mood",
    val focalLengthMm: String = "24mm",
    val aperture: String = "f/1.6",
    val shutterSpeed: String = "1/120s",
    val iso: String = "ISO 64",
    val dateText: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val moodLabel: String = "طبيعي"
)

data class CapturedPhoto(
    val id: String,
    val uri: Uri,
    val filePath: String?,
    val timestampMs: Long,
    val exif: ExifMetadata,
    val appliedParams: EditParams = EditParams()
)

data class HardwareCapabilities(
    val hasUltraWide: Boolean = false,
    val hasFrontCamera: Boolean = true,
    val hasFlash: Boolean = true,
    val supportsHardwareBokeh: Boolean = false,
    val supportsHardwareHdr: Boolean = false,
    val supportsHardwareNight: Boolean = false,
    val supportsFaceRetouch: Boolean = false,
    val supportsOis: Boolean = false,
    val supportsEis: Boolean = false,
    val minZoom: Float = 1f,
    val maxZoom: Float = 8f,
    val isoMin: Int = 50,
    val isoMax: Int = 3200,
    val shutterMinNs: Long = 100_000L,
    val shutterMaxNs: Long = 250_000_000L,
    val sensorName: String = ""
)

data class ProControlsState(
    val manualEnabled: Boolean = false,
    val iso: Int = 100,
    val shutterNs: Long = 8_333_333L, // 1/120s
    val evBias: Float = 0f,           // -2 .. +2
    val kelvin: Int = 5200,           // 2800 .. 8000
    val autoWhiteBalance: Boolean = true
)
