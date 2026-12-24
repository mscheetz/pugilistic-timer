package com.pugilistic.timer.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class AccentPreset(val name: String, val argb: Int)

data class HsvColor(val hue: Float, val saturation: Float, val value: Float)

/**
 * Pure-Kotlin colour utilities for the user-selectable accent colour: presets,
 * HSV conversion for the picker, and contrast-aware light/dark variants.
 */
object AccentColors {

    /**
     * Canonical "Pugilistic red" used by the picker and stored as the default.
     * When selected, the theme keeps the original hand-tuned red palette.
     */
    const val DEFAULT_ARGB: Int = 0xFFD7263D.toInt()

    const val LIGHT_SURFACE_ARGB: Int = 0xFFF6F2EA.toInt()
    const val DARK_SURFACE_ARGB: Int = 0xFF0E0E10.toInt()
    const val WHITE_ARGB: Int = 0xFFFFFFFF.toInt()
    const val LIGHT_ON_ACCENT_ARGB: Int = 0xFF1D1B18.toInt()
    const val DARK_ON_ACCENT_ARGB: Int = 0xFF17090B.toInt()
    const val MIN_ACCENT_CONTRAST: Double = 4.5

    val presets: List<AccentPreset> = listOf(
        AccentPreset("Red", DEFAULT_ARGB),
        AccentPreset("Orange", 0xFFEA580C.toInt()),
        AccentPreset("Amber", 0xFFD97706.toInt()),
        AccentPreset("Green", 0xFF16A34A.toInt()),
        AccentPreset("Teal", 0xFF0D9488.toInt()),
        AccentPreset("Blue", 0xFF2563EB.toInt()),
        AccentPreset("Purple", 0xFF7C3AED.toInt()),
        AccentPreset("Pink", 0xFFDB2777.toInt()),
    )

    fun normalize(argb: Int): Int = argb or 0xFF000000.toInt()

    fun isDefault(argb: Int): Boolean = normalize(argb) == DEFAULT_ARGB

    fun displayName(argb: Int): String =
        presets.firstOrNull { it.argb == normalize(argb) }?.name ?: "Custom"

    fun hex(argb: Int): String = String.format(Locale.ROOT, "#%06X", normalize(argb) and 0xFFFFFF)

    fun toHsv(argb: Int): HsvColor {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maximum = max(r, max(g, b))
        val minimum = min(r, min(g, b))
        val delta = maximum - minimum

        val hue = when {
            delta == 0f -> 0f
            maximum == r -> 60f * (((g - b) / delta) % 6f)
            maximum == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val saturation = if (maximum == 0f) 0f else delta / maximum
        return HsvColor(hue = hue, saturation = saturation, value = maximum)
    }

    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)

        val chroma = v * s
        val section = h / 60f
        val x = chroma * (1f - abs(section % 2f - 1f))
        val m = v - chroma

        val (r1, g1, b1) = when (section.toInt()) {
            0 -> Triple(chroma, x, 0f)
            1 -> Triple(x, chroma, 0f)
            2 -> Triple(0f, chroma, x)
            3 -> Triple(0f, x, chroma)
            4 -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /** WCAG relative luminance for an opaque ARGB colour. */
    fun relativeLuminance(argb: Int): Double {
        fun linear(channel: Int): Double {
            val c = channel / 255.0
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return 0.2126 * linear(r) + 0.7152 * linear(g) + 0.0722 * linear(b)
    }

    fun contrastRatio(argb1: Int, argb2: Int): Double {
        val l1 = relativeLuminance(argb1)
        val l2 = relativeLuminance(argb2)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /** Picks whichever of [darkOption] / [white] reads better on [backgroundArgb]. */
    fun bestOnColor(
        backgroundArgb: Int,
        darkOption: Int = LIGHT_ON_ACCENT_ARGB,
    ): Int {
        val lightContrast = contrastRatio(WHITE_ARGB, backgroundArgb)
        val darkContrast = contrastRatio(darkOption, backgroundArgb)
        return if (lightContrast >= darkContrast) WHITE_ARGB else darkOption
    }

    /**
     * Returns [argb] unchanged when it is readable on [backgroundArgb]; otherwise
     * adjusts HSV value (and, on dark backgrounds, saturation as a last resort)
     * just enough to reach [minContrast]. Hue is preserved so the picked colour
     * stays recognisable in both light and dark themes.
     */
    fun readableOn(
        argb: Int,
        backgroundArgb: Int,
        minContrast: Double = MIN_ACCENT_CONTRAST,
    ): Int {
        val base = normalize(argb)
        if (contrastRatio(base, backgroundArgb) >= minContrast) return base

        val hsv = toHsv(base)
        val darkBackground = relativeLuminance(backgroundArgb) < 0.5

        if (darkBackground) {
            val brightest = hsvToArgb(hsv.hue, hsv.saturation, 1f)
            if (contrastRatio(brightest, backgroundArgb) >= minContrast) {
                var low = hsv.value
                var high = 1f
                var best = brightest
                repeat(24) {
                    val mid = (low + high) / 2f
                    val candidate = hsvToArgb(hsv.hue, hsv.saturation, mid)
                    if (contrastRatio(candidate, backgroundArgb) >= minContrast) {
                        best = candidate
                        high = mid
                    } else {
                        low = mid
                    }
                }
                return best
            }

            // Highly saturated blues and violets cannot get light enough at any
            // value, so desaturate toward white until readable.
            var low = 0f
            var high = hsv.saturation
            var best = WHITE_ARGB
            repeat(24) {
                val mid = (low + high) / 2f
                val candidate = hsvToArgb(hsv.hue, mid, 1f)
                if (contrastRatio(candidate, backgroundArgb) >= minContrast) {
                    best = candidate
                    low = mid
                } else {
                    high = mid
                }
            }
            return best
        }

        // Light background: darken until readable; pure black always passes.
        var low = 0f
        var high = hsv.value
        var best = 0xFF000000.toInt()
        repeat(24) {
            val mid = (low + high) / 2f
            val candidate = hsvToArgb(hsv.hue, hsv.saturation, mid)
            if (contrastRatio(candidate, backgroundArgb) >= minContrast) {
                best = candidate
                low = mid
            } else {
                high = mid
            }
        }
        return best
    }
}
