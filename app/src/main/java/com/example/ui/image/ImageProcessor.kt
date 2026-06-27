package com.example.ui.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import kotlin.math.max
import kotlin.math.min

object ImageProcessor {

    data class AdjustmentState(
        val exposure: Float = 0f,       // -1f to 1f
        val contrast: Float = 0f,       // -1f to 1f
        val highlights: Float = 0f,     // -1f to 1f
        val shadows: Float = 0f,        // -1f to 1f
        val temperature: Float = 0f,    // -1f to 1f
        val tint: Float = 0f,           // -1f to 1f
        val saturation: Float = 0f,     // -1f to 1f
        val vibrance: Float = 0f,       // -1f to 1f
        val clarity: Float = 0f,        // -1f to 1f
        val vignette: Float = 0f,       // 0f to 1f
        val lightLeakType: String = "None", // "None", "Golden Hour", "Neon Rose", "Sun Flare", "Prism"
        val lightLeakIntensity: Float = 0f, // 0f to 1f
        val curvePoints: List<Offset> = listOf(Offset(0f, 0f), Offset(1f, 1f)) // Curves path
    )

    val FILTER_CATEGORIES = listOf(
        "Cinematic",
        "Cyberpunk",
        "Vintage",
        "Pastel",
        "Noir",
        "Teal & Orange",
        "Nordic Cold",
        "Warm Sunset",
        "Neon Glow",
        "Aura"
    )

    fun getFilterName(category: String, idx: Int): String {
        return when (category) {
            "Cinematic" -> "Cinema #$idx"
            "Cyberpunk" -> "Cyberpunk #$idx"
            "Vintage" -> "Vintage #$idx"
            "Pastel" -> "Pastel #$idx"
            "Noir" -> "Noir Mono #$idx"
            "Teal & Orange" -> "TealOrange #$idx"
            "Nordic Cold" -> "Nordic Cold #$idx"
            "Warm Sunset" -> "Sunset Warm #$idx"
            "Neon Glow" -> "Neon Glow #$idx"
            "Aura" -> "Aura Prism #$idx"
            else -> "Filter #$idx"
        }
    }

    private fun generateFilterState(category: String, idx: Int): AdjustmentState {
        val step = idx / 40f // goes from 0.025f to 1f
        return when (category) {
            "Cinematic" -> {
                AdjustmentState(
                    exposure = -0.15f + (step * 0.2f),
                    contrast = 0.1f + (step * 0.4f),
                    temperature = -0.2f + (step * 0.3f),
                    saturation = -0.05f - (step * 0.1f),
                    vignette = 0.05f + (step * 0.35f),
                    curvePoints = listOf(Offset(0f, 0f), Offset(0.25f, 0.15f * step), Offset(0.75f, 1f - (0.15f * step)), Offset(1f, 1f))
                )
            }
            "Cyberpunk" -> {
                AdjustmentState(
                    exposure = -0.05f + (step * 0.1f),
                    contrast = 0.15f + (step * 0.25f),
                    temperature = -0.6f + (step * 0.4f),
                    tint = 0.1f + (step * 0.4f),
                    saturation = 0.2f + (step * 0.3f),
                    vignette = 0.1f + (step * 0.2f),
                    lightLeakType = "Neon Rose",
                    lightLeakIntensity = 0.15f + (step * 0.4f)
                )
            }
            "Vintage" -> {
                AdjustmentState(
                    exposure = 0.02f + (step * 0.1f),
                    contrast = -0.25f + (step * 0.3f),
                    temperature = 0.05f + (step * 0.25f),
                    saturation = -0.4f + (step * 0.25f),
                    vignette = 0.1f + (step * 0.35f),
                    curvePoints = listOf(Offset(0f, 0.05f + (step * 0.12f)), Offset(0.3f, 0.25f + (step * 0.1f)), Offset(0.7f, 0.75f - (step * 0.1f)), Offset(1f, 0.95f - (step * 0.05f)))
                )
            }
            "Pastel" -> {
                AdjustmentState(
                    exposure = 0.15f + (step * 0.15f),
                    contrast = -0.3f + (step * 0.2f),
                    temperature = -0.1f + (step * 0.2f),
                    saturation = -0.2f + (step * 0.3f),
                    tint = step * 0.15f
                )
            }
            "Noir" -> {
                AdjustmentState(
                    exposure = -0.1f + (step * 0.2f),
                    contrast = 0.15f + (step * 0.5f),
                    saturation = -1.00f,
                    vignette = 0.1f + (step * 0.4f),
                    curvePoints = listOf(Offset(0f, 0f), Offset(0.35f, 0.20f * step), Offset(0.65f, 1f - (0.20f * step)), Offset(1f, 1f))
                )
            }
            "Teal & Orange" -> {
                AdjustmentState(
                    contrast = 0.1f + (step * 0.3f),
                    temperature = 0.15f + (step * 0.35f),
                    tint = -0.1f - (step * 0.35f),
                    saturation = 0.05f + (step * 0.25f),
                    vignette = 0.05f + (step * 0.2f)
                )
            }
            "Nordic Cold" -> {
                AdjustmentState(
                    exposure = 0.05f + (step * 0.15f),
                    contrast = 0.05f + (step * 0.2f),
                    temperature = -0.15f - (step * 0.45f),
                    saturation = -0.1f - (step * 0.35f)
                )
            }
            "Warm Sunset" -> {
                AdjustmentState(
                    exposure = 0.04f + (step * 0.1f),
                    contrast = 0.1f + (step * 0.2f),
                    temperature = 0.2f + (step * 0.45f),
                    tint = 0.05f + (step * 0.2f),
                    saturation = 0.1f + (step * 0.3f),
                    lightLeakType = "Golden Hour",
                    lightLeakIntensity = 0.15f + (step * 0.45f)
                )
            }
            "Neon Glow" -> {
                AdjustmentState(
                    exposure = 0.05f + (step * 0.15f),
                    contrast = 0.1f + (step * 0.3f),
                    saturation = 0.2f + (step * 0.5f),
                    lightLeakType = "Sun Flare",
                    lightLeakIntensity = 0.1f + (step * 0.45f)
                )
            }
            "Aura" -> {
                AdjustmentState(
                    exposure = 0.05f + (step * 0.15f),
                    contrast = 0.05f + (step * 0.25f),
                    temperature = 0.1f + (step * 0.2f),
                    lightLeakType = "Prism",
                    lightLeakIntensity = 0.1f + (step * 0.45f)
                )
            }
            else -> AdjustmentState()
        }
    }

    // Predefined filters as presets of AdjustmentState
    val FILTERS: Map<String, AdjustmentState> by lazy {
        val map = LinkedHashMap<String, AdjustmentState>()
        map["Original"] = AdjustmentState()
        
        for (cat in FILTER_CATEGORIES) {
            for (i in 1..40) {
                val name = getFilterName(cat, i)
                map[name] = generateFilterState(cat, i)
            }
        }
        map
    }

    /**
     * Applies adjustments to the input bitmap on the CPU.
     * We resize the preview bitmap to prevent OutOfMemory and ensure 60fps real-time updates.
     */
    fun processImage(src: Bitmap, adjustments: AdjustmentState): Bitmap {
        val width = src.width
        val height = src.height

        // Create a copy of the source bitmap to apply destructive pixel manipulation
        val outBitmap = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(outBitmap)

        // 1. Core Color matrix (Exposure, Contrast, Saturation, Temperature, Tint)
        applyColorMatrixAdjustments(outBitmap, adjustments)

        // 2. Curves lookup table (LUT) mapping (highly optimized pixel loop)
        if (adjustments.curvePoints.isNotEmpty() && adjustments.curvePoints != listOf(Offset(0f, 0f), Offset(1f, 1f))) {
            applyCurvesLUT(outBitmap, adjustments.curvePoints)
        }

        // 3. Vignette
        if (adjustments.vignette > 0f) {
            applyVignette(canvas, width, height, adjustments.vignette)
        }

        // 4. Light Leak overlays
        if (adjustments.lightLeakType != "None" && adjustments.lightLeakIntensity > 0f) {
            applyLightLeak(canvas, width, height, adjustments.lightLeakType, adjustments.lightLeakIntensity)
        }

        return outBitmap
    }

    private fun applyColorMatrixAdjustments(bitmap: Bitmap, state: AdjustmentState) {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // Precompute adjustment multipliers
        val exp = state.exposure * 255f // Add directly to RGB channels
        val con = (state.contrast + 1f).let { if (it < 0) 0f else it * it } // Contrast multiplier
        val sat = state.saturation + 1f // Saturation multiplier

        // Temperature adjustments: warm (shifts toward red/yellow), cool (shifts toward blue)
        val tempR = if (state.temperature > 0f) 1f + state.temperature * 0.25f else 1f + state.temperature * 0.1f
        val tempB = if (state.temperature > 0f) 1f - state.temperature * 0.20f else 1f - state.temperature * 0.35f
        val tempG = 1f + state.tint * 0.15f // Simple green/magenta shift

        // Highly optimized pixel manipulation loop
        for (i in pixels.indices) {
            val color = pixels[i]
            var r = (color shr 16) and 0xFF
            var g = (color shr 8) and 0xFF
            var b = color and 0xFF
            val a = (color shr 24) and 0xFF

            // Apply Exposure (Offset)
            if (exp != 0f) {
                r = (r + exp).toInt().coerceIn(0, 255)
                g = (g + exp).toInt().coerceIn(0, 255)
                b = (b + exp).toInt().coerceIn(0, 255)
            }

            // Apply Contrast (Scale around 128 mid-grey)
            if (con != 1f) {
                r = (((r - 128) * con) + 128).toInt().coerceIn(0, 255)
                g = (((g - 128) * con) + 128).toInt().coerceIn(0, 255)
                b = (((b - 128) * con) + 128).toInt().coerceIn(0, 255)
            }

            // Apply Saturation (Luminance preservation formula)
            if (sat != 1f) {
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b)
                r = (lum + (r - lum) * sat).toInt().coerceIn(0, 255)
                g = (lum + (g - lum) * sat).toInt().coerceIn(0, 255)
                b = (lum + (b - lum) * sat).toInt().coerceIn(0, 255)
            }

            // Apply Temperature & Tint Color Balance
            if (tempR != 1f || tempG != 1f || tempB != 1f) {
                r = (r * tempR).toInt().coerceIn(0, 255)
                g = (g * tempG).toInt().coerceIn(0, 255)
                b = (b * tempB).toInt().coerceIn(0, 255)
            }

            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }

    private fun applyCurvesLUT(bitmap: Bitmap, points: List<Offset>) {
        if (points.size < 2) return

        // 1. Generate 256-value Lookup Table using linear interpolation
        val lut = IntArray(256)
        val sortedPoints = points.sortedBy { it.x }

        for (x in 0..255) {
            val xNorm = x / 255f
            
            // Find bounding points
            var pLower = sortedPoints.first()
            var pUpper = sortedPoints.last()
            
            for (i in 0 until sortedPoints.size - 1) {
                if (sortedPoints[i].x <= xNorm && sortedPoints[i + 1].x >= xNorm) {
                    pLower = sortedPoints[i]
                    pUpper = sortedPoints[i + 1]
                    break
                }
            }
            
            val mappedY = if (pUpper.x == pLower.x) {
                pLower.y
            } else {
                val t = (xNorm - pLower.x) / (pUpper.x - pLower.x)
                pLower.y + t * (pUpper.y - pLower.y)
            }
            
            // Map [0..1] output back to [0..255] and clamp
            lut[x] = (mappedY * 255f).toInt().coerceIn(0, 255)
        }

        // 2. Apply LUT to image pixels
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val color = pixels[i]
            val a = (color shr 24) and 0xFF
            val r = lut[(color shr 16) and 0xFF]
            val g = lut[(color shr 8) and 0xFF]
            val b = lut[color and 0xFF]
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }

    private fun applyVignette(canvas: Canvas, w: Int, h: Int, intensity: Float) {
        val radius = max(w, h) * 0.75f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
            val gradient = RadialGradient(
                w / 2f, h / 2f, radius,
                intArrayOf(Color.TRANSPARENT, Color.argb((intensity * 180).toInt(), 12, 12, 16), Color.argb((intensity * 245).toInt(), 5, 5, 8)),
                floatArrayOf(0.0f, 0.6f, 1.0f),
                Shader.TileMode.CLAMP
            )
            shader = gradient
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    }

    private fun applyLightLeak(canvas: Canvas, w: Int, h: Int, type: String, intensity: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isDither = true
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN) // Screen blend mode for light leaks!
        }

        when (type) {
            "Golden Hour" -> {
                // Golden glowing sun coming from top left corner
                paint.shader = RadialGradient(
                    0f, 0f, max(w, h) * 0.85f,
                    intArrayOf(
                        Color.argb((intensity * 220).toInt(), 255, 160, 40),
                        Color.argb((intensity * 110).toInt(), 255, 110, 20),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0.0f, 0.40f, 1.0f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            "Neon Rose" -> {
                // Indigo/magenta glow from opposite corners
                paint.shader = RadialGradient(
                    w.toFloat(), h.toFloat(), max(w, h) * 0.95f,
                    intArrayOf(
                        Color.argb((intensity * 230).toInt(), 255, 30, 150),
                        Color.argb((intensity * 100).toInt(), 140, 20, 255),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.5f, 1.0f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

                // Secondary cyan glow from top-left
                val secondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    isDither = true
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                    shader = RadialGradient(
                        0f, 0f, max(w, h) * 0.6f,
                        intArrayOf(
                            Color.argb((intensity * 150).toInt(), 0, 240, 255),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 1.0f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), secondaryPaint)
            }
            "Sun Flare" -> {
                // Halo flare centered around the center/top
                paint.shader = RadialGradient(
                    w * 0.4f, h * 0.3f, max(w, h) * 0.55f,
                    intArrayOf(
                        Color.argb((intensity * 240).toInt(), 255, 235, 200),
                        Color.argb((intensity * 140).toInt(), 255, 180, 100),
                        Color.argb((intensity * 40).toInt(), 255, 80, 50),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.15f, 0.6f, 1.0f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            "Prism" -> {
                // Diagonal rainbow streak slicing across the image
                paint.shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((intensity * 70).toInt(), 255, 50, 50),
                        Color.argb((intensity * 90).toInt(), 255, 170, 50),
                        Color.argb((intensity * 90).toInt(), 50, 255, 100),
                        Color.argb((intensity * 90).toInt(), 50, 180, 255),
                        Color.argb((intensity * 70).toInt(), 180, 50, 255),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0.0f, 0.35f, 0.42f, 0.50f, 0.58f, 0.65f, 1.0f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
        }
    }
}
