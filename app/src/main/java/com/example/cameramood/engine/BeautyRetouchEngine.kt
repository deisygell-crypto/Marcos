package com.example.cameramood.engine

import android.graphics.Bitmap
import kotlin.math.abs

data class BeautyParams(
    val smooth: Float = 0f,    // 0f .. 1f — edge-preserving YCbCr skin smoothing
    val radiance: Float = 0f,  // 0f .. 1f — natural face/skin luminance lift
    val evenTone: Float = 0f,  // 0f .. 1f — gentle rosy warm skin balance
    val clarity: Float = 0f    // 0f .. 1f — sharp eyes / hair / detail recovery
) {
    val isActive: Boolean
        get() = smooth > 0.02f || radiance > 0.02f || evenTone > 0.02f || clarity > 0.02f
}

/**
 * Real edge-preserving YCbCr Skin Retouch & Beauty Engine.
 * Smooths pores & unevenness strictly inside the human skin color locus while
 * preserving sharp edges (eyes, brows, lashes, lips, hair) via bilateral luminance gating.
 */
object BeautyRetouchEngine {

    fun applyBeauty(src: Bitmap, params: BeautyParams, isPreview: Boolean = false): Bitmap {
        if (!params.isActive) return src

        val w = src.width
        val h = src.height
        val size = w * h
        val pixels = IntArray(size)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val out = pixels.clone()
        val smoothStrength = params.smooth.coerceIn(0f, 1f)
        val radStrength = params.radiance.coerceIn(0f, 1f)
        val toneStrength = params.evenTone.coerceIn(0f, 1f)
        val clarityStrength = params.clarity.coerceIn(0f, 1f)

        // Precompute soft skin mask in YCbCr space (works across light, medium & deep skin tones)
        val skinMask = FloatArray(size)
        val luma = IntArray(size)
        for (i in 0 until size) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val y = (0.299f * r + 0.587f * g + 0.114f * b).toInt().coerceIn(0, 255)
            val cb = (128f - 0.168736f * r - 0.331264f * g + 0.5f * b)
            val cr = (128f + 0.5f * r - 0.418688f * g - 0.081312f * b)
            luma[i] = y

            if (y > 42 && y < 248 && cb in 74f..130f && cr in 130f..178f) {
                // Soft elliptical falloff inside skin locus to avoid harsh mask boundaries
                val dCb = (cb - 102f) / 28f
                val dCr = (cr - 154f) / 24f
                val d = dCb * dCb + dCr * dCr
                skinMask[i] = (1f - d).coerceIn(0f, 1f)
            }
        }

        // Fast edge-preserving bilateral sampling radius
        val step = if (isPreview) 2 else 3
        val offsets = if (isPreview) {
            intArrayOf(-step, 0, step)
        } else {
            intArrayOf(-step * 2, -step, 0, step, step * 2)
        }
        val sigmaLum = 18f + smoothStrength * 20f

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val idx = row + x
                val mask = skinMask[idx]
                val c0 = pixels[idx]
                var r0 = (c0 shr 16) and 0xFF
                var g0 = (c0 shr 8) and 0xFF
                var b0 = c0 and 0xFF

                if (mask > 0.04f && smoothStrength > 0.02f) {
                    val y0 = luma[idx]
                    var sumR = 0f
                    var sumG = 0f
                    var sumB = 0f
                    var sumW = 0f

                    for (dy in offsets) {
                        val ny = (y + dy).coerceIn(0, h - 1)
                        val nRow = ny * w
                        for (dx in offsets) {
                            val nx = (x + dx).coerceIn(0, w - 1)
                            val nIdx = nRow + nx
                            val lumDiff = abs(luma[nIdx] - y0)
                            // Edge-preservation gate: stops smoothing across eyes, lips, hair & brows!
                            if (lumDiff < sigmaLum * 2.1f) {
                                val weight = 1f - (lumDiff / (sigmaLum * 2.2f))
                                val nc = pixels[nIdx]
                                sumR += ((nc shr 16) and 0xFF) * weight
                                sumG += ((nc shr 8) and 0xFF) * weight
                                sumB += (nc and 0xFF) * weight
                                sumW += weight
                            }
                        }
                    }

                    if (sumW > 0.001f) {
                        val br = sumR / sumW
                        val bg = sumG / sumW
                        val bb = sumB / sumW
                        // Blend smoothly with original micro-texture (keeps pores subtly natural, never plastic!)
                        val blend = (mask * smoothStrength * 0.78f).coerceIn(0f, 0.80f)
                        r0 = (r0 * (1f - blend) + br * blend).toInt()
                        g0 = (g0 * (1f - blend) + bg * blend).toInt()
                        b0 = (b0 * (1f - blend) + bb * blend).toInt()
                    }
                }

                // Natural skin radiance (soft midtone lift strictly on skin)
                if (mask > 0.04f && radStrength > 0.02f) {
                    val lift = mask * radStrength * 22f
                    val highlightGuard = 1f - ((r0 / 255f) * (r0 / 255f)) * 0.55f
                    r0 = (r0 + lift * highlightGuard).toInt().coerceIn(0, 255)
                    g0 = (g0 + lift * 0.94f * highlightGuard).toInt().coerceIn(0, 255)
                    b0 = (b0 + lift * 0.86f * highlightGuard).toInt().coerceIn(0, 255)
                }

                // Even healthy rosy tone (subtly reduces green/yellow cast without orange overload)
                if (mask > 0.04f && toneStrength > 0.02f) {
                    val shift = mask * toneStrength * 10f
                    r0 = (r0 + shift).toInt().coerceIn(0, 255)
                    g0 = (g0 + shift * 0.15f).toInt().coerceIn(0, 255)
                    b0 = (b0 + shift * 0.35f).toInt().coerceIn(0, 255)
                }

                // Natural eye/hair/detail pop on non-skin edges (restores crispness!)
                if (clarityStrength > 0.02f && mask < 0.35f && x in 1 until w - 1 && y in 1 until h - 1) {
                    val lumN = (luma[idx - 1] + luma[idx + 1] + luma[idx - w] + luma[idx + w]) shr 2
                    val detail = (luma[idx] - lumN) * clarityStrength * 0.85f
                    r0 = (r0 + detail).toInt().coerceIn(0, 255)
                    g0 = (g0 + detail).toInt().coerceIn(0, 255)
                    b0 = (b0 + detail).toInt().coerceIn(0, 255)
                }

                out[idx] = (0xFF shl 24) or (r0 shl 16) or (g0 shl 8) or b0
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, w, 0, 0, w, h)
        }
    }
}
