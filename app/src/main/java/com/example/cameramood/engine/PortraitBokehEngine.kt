package com.example.cameramood.engine

import android.graphics.Bitmap
import com.example.cameramood.model.BokehStyle
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min

/**
 * Real Portrait Depth & Bokeh Engine powered by on-device ML Kit Selfie Segmentation.
 * Supports smooth feathered subject isolation, adjustable aperture f/1.2 - f/16,
 * and distinct Vivo/Zeiss/iPhone optical bokeh characters.
 */
class PortraitBokehEngine {
    private val segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        Segmentation.getClient(options)
    }

    suspend fun applyPortraitBokeh(
        src: Bitmap,
        apertureF: Float,
        style: BokehStyle
    ): Bitmap = withContext(Dispatchers.Default) {
        if (apertureF >= 14f) return@withContext src

        val mask = detectPersonMask(src)
        val w = src.width
        val h = src.height

        // Map aperture f/1.2 .. f/14 -> blur radius on downscaled working copy
        val strength = ((14f - apertureF.coerceIn(1.2f, 14f)) / 12.8f)
        val scale = 0.25f
        val bw = (w * scale).toInt().coerceAtLeast(32)
        val bh = (h * scale).toInt().coerceAtLeast(32)
        val small = Bitmap.createScaledBitmap(src, bw, bh, true)
        val radius = (2 + (strength * 14f).toInt()).coerceIn(2, 18)
        val blurredSmall = boxBlur(small, radius, style)
        if (small !== src) small.recycle()
        val blurredFull = Bitmap.createScaledBitmap(blurredSmall, w, h, true)
        blurredSmall.recycle()

        val fgPixels = IntArray(w * h)
        val bgPixels = IntArray(w * h)
        src.getPixels(fgPixels, 0, w, 0, 0, w, h)
        blurredFull.getPixels(bgPixels, 0, w, 0, 0, w, h)
        blurredFull.recycle()

        val outPixels = IntArray(w * h)
        if (mask != null) {
            val mw = mask.width
            val mh = mask.height
            val maskFloats = mask.confidences
            for (y in 0 until h) {
                val my = ((y.toFloat() / h) * mh).toInt().coerceIn(0, mh - 1)
                val row = y * w
                val mRow = my * mw
                for (x in 0 until w) {
                    val mx = ((x.toFloat() / w) * mw).toInt().coerceIn(0, mw - 1)
                    // Soft feather transition between background & subject
                    val raw = maskFloats[mRow + mx]
                    val alpha = smoothStep(0.32f, 0.78f, raw)
                    val idx = row + x
                    val fc = fgPixels[idx]
                    val bc = bgPixels[idx]
                    val r = (((fc shr 16) and 0xFF) * alpha + ((bc shr 16) and 0xFF) * (1f - alpha)).toInt()
                    val g = (((fc shr 8) and 0xFF) * alpha + ((bc shr 8) and 0xFF) * (1f - alpha)).toInt()
                    val b = ((fc and 0xFF) * alpha + (bc and 0xFF) * (1f - alpha)).toInt()
                    outPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        } else {
            // Subtle optical falloff when no human subject is detected (product / macro style)
            val cx = w * 0.5f
            val cy = h * 0.45f
            val maxR = max(w, h) * 0.62f
            for (y in 0 until h) {
                val dy = y - cy
                val row = y * w
                for (x in 0 until w) {
                    val dx = x - cx
                    val d = kotlin.math.sqrt(dx * dx + dy * dy) / maxR
                    val alpha = 1f - smoothStep(0.36f, 0.92f, d)
                    val idx = row + x
                    val fc = fgPixels[idx]
                    val bc = bgPixels[idx]
                    val r = (((fc shr 16) and 0xFF) * alpha + ((bc shr 16) and 0xFF) * (1f - alpha)).toInt()
                    val g = (((fc shr 8) and 0xFF) * alpha + ((bc shr 8) and 0xFF) * (1f - alpha)).toInt()
                    val b = ((fc and 0xFF) * alpha + (bc and 0xFF) * (1f - alpha)).toInt()
                    outPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }

        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPixels, 0, w, 0, 0, w, h)
        }
    }

    private data class MaskData(val width: Int, val height: Int, val confidences: FloatArray)

    private suspend fun detectPersonMask(bmp: Bitmap): MaskData? =
        suspendCancellableCoroutine { cont ->
            val scaled = if (max(bmp.width, bmp.height) > 768) {
                val ratio = 768f / max(bmp.width, bmp.height)
                Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt(), (bmp.height * ratio).toInt(), true)
            } else bmp
            val image = InputImage.fromBitmap(scaled, 0)
            segmenter.process(image)
                .addOnSuccessListener { segMask ->
                    val w = segMask.width
                    val h = segMask.height
                    val buf = segMask.buffer
                    buf.rewind()
                    val arr = FloatArray(w * h)
                    var fgPixels = 0
                    for (i in arr.indices) {
                        val v = buf.float
                        arr[i] = v
                        if (v > 0.6f) fgPixels++
                    }
                    if (scaled !== bmp) scaled.recycle()
                    // Only treat as person mask if subject covers meaningful portion of frame
                    if (fgPixels > arr.size * 0.04f) cont.resume(MaskData(w, h, arr))
                    else cont.resume(null)
                }
                .addOnFailureListener {
                    if (scaled !== bmp) scaled.recycle()
                    cont.resume(null)
                }
        }

    private fun boxBlur(src: Bitmap, radius: Int, style: BokehStyle): Bitmap {
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)

        // Optional highlight bloom for creamy Biotar/Sonnar bokeh discs
        if (style == BokehStyle.BIOTAR || style == BokehStyle.SONNAR) {
            val warm = if (style == BokehStyle.SONNAR) 14 else 4
            for (i in pix.indices) {
                val c = pix[i]
                var r = (c shr 16) and 0xFF
                var g = (c shr 8) and 0xFF
                var b = c and 0xFF
                val lum = (r * 3 + g * 6 + b) / 10
                if (lum > 185) {
                    val boost = (lum - 185) / 2
                    r = min(255, r + boost + warm)
                    g = min(255, g + boost + (warm / 2))
                    b = min(255, b + boost)
                    pix[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }

        val tmp = IntArray(w * h)
        val out = IntArray(w * h)
        val passes = if (style == BokehStyle.PLANAR) 1 else 2

        var cur = pix
        repeat(passes) {
            // Horizontal pass
            for (y in 0 until h) {
                val row = y * w
                var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                for (x in 0..min(radius, w - 1)) {
                    val c = cur[row + x]
                    sr += (c shr 16) and 0xFF; sg += (c shr 8) and 0xFF; sb += c and 0xFF; cnt++
                }
                for (x in 0 until w) {
                    tmp[row + x] = (0xFF shl 24) or ((sr / cnt) shl 16) or ((sg / cnt) shl 8) or (sb / cnt)
                    val addX = x + radius + 1
                    if (addX < w) {
                        val c = cur[row + addX]
                        sr += (c shr 16) and 0xFF; sg += (c shr 8) and 0xFF; sb += c and 0xFF; cnt++
                    }
                    val remX = x - radius
                    if (remX >= 0) {
                        val c = cur[row + remX]
                        sr -= (c shr 16) and 0xFF; sg -= (c shr 8) and 0xFF; sb -= c and 0xFF; cnt--
                    }
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                for (y in 0..min(radius, h - 1)) {
                    val c = tmp[y * w + x]
                    sr += (c shr 16) and 0xFF; sg += (c shr 8) and 0xFF; sb += c and 0xFF; cnt++
                }
                for (y in 0 until h) {
                    out[y * w + x] = (0xFF shl 24) or ((sr / cnt) shl 16) or ((sg / cnt) shl 8) or (sb / cnt)
                    val addY = y + radius + 1
                    if (addY < h) {
                        val c = tmp[addY * w + x]
                        sr += (c shr 16) and 0xFF; sg += (c shr 8) and 0xFF; sb += c and 0xFF; cnt++
                    }
                    val remY = y - radius
                    if (remY >= 0) {
                        val c = tmp[remY * w + x]
                        sr -= (c shr 16) and 0xFF; sg -= (c shr 8) and 0xFF; sb -= c and 0xFF; cnt--
                    }
                }
            }
            cur = out.clone()
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, w, 0, 0, w, h)
        }
    }

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
