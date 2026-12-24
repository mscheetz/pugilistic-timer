package com.pugilistic.timer.data

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentColorsTest {

    private val customColors = listOf(
        0xFF123456.toInt(),
        0xFF7F1D1D.toInt(),
        0xFFFDE047.toInt(),
        0xFF8B5CF6.toInt(),
        0xFF94A3B8.toInt(),
    )

    @Test
    fun default_isRed_andFirstPreset() {
        assertEquals(0xFFD7263D.toInt(), AccentColors.DEFAULT_ARGB)
        assertEquals(AccentPreset("Red", AccentColors.DEFAULT_ARGB), AccentColors.presets.first())
        assertTrue(AccentColors.isDefault(AccentColors.DEFAULT_ARGB))
        assertTrue(AccentColors.isDefault(0x00D7263D))
        assertFalse(AccentColors.isDefault(0xFF2563EB.toInt()))
        assertEquals(8, AccentColors.presets.size)
        assertEquals(
            listOf("Red", "Orange", "Amber", "Green", "Teal", "Blue", "Purple", "Pink"),
            AccentColors.presets.map { it.name },
        )
    }

    @Test
    fun labelsAndHex_normalizeAlphaAndNameKnownPresets() {
        assertEquals("Red", AccentColors.displayName(AccentColors.DEFAULT_ARGB))
        assertEquals("Blue", AccentColors.displayName(0xFF2563EB.toInt()))
        assertEquals("Custom", AccentColors.displayName(0xFF123456.toInt()))
        assertEquals("#D7263D", AccentColors.hex(AccentColors.DEFAULT_ARGB))
        assertEquals("#2563EB", AccentColors.hex(0x002563EB))
        assertEquals(0xFF2563EB.toInt(), AccentColors.normalize(0x002563EB))
    }

    @Test
    fun hsvConversion_matchesKnownColorsAndRoundTrips() {
        val red = AccentColors.toHsv(0xFFFF0000.toInt())
        assertEquals(0f, red.hue, 0.01f)
        assertEquals(1f, red.saturation, 0.001f)
        assertEquals(1f, red.value, 0.001f)

        val green = AccentColors.toHsv(0xFF00FF00.toInt())
        assertEquals(120f, green.hue, 0.01f)

        val blue = AccentColors.toHsv(0xFF0000FF.toInt())
        assertEquals(240f, blue.hue, 0.01f)

        val gray = AccentColors.toHsv(0xFF808080.toInt())
        assertEquals(0f, gray.saturation, 0.001f)
        assertEquals(128f / 255f, gray.value, 0.001f)

        assertEquals(0xFF00FF00.toInt(), AccentColors.hsvToArgb(120f, 1f, 1f))
        assertEquals(0xFF0000FF.toInt(), AccentColors.hsvToArgb(240f, 1f, 1f))
        assertEquals(0xFFFF0000.toInt(), AccentColors.hsvToArgb(360f, 1f, 1f))
        assertEquals(0xFF0000FF.toInt(), AccentColors.hsvToArgb(-120f, 1f, 1f))
        assertEquals(0xFFFFFFFF.toInt(), AccentColors.hsvToArgb(45f, 0f, 1f))
        assertEquals(0xFF000000.toInt(), AccentColors.hsvToArgb(45f, 1f, 0f))

        (AccentColors.presets.map { it.argb } + customColors).forEach { argb ->
            val hsv = AccentColors.toHsv(argb)
            val roundTripped = AccentColors.hsvToArgb(hsv.hue, hsv.saturation, hsv.value)
            assertChannelClose(argb, roundTripped)
        }
    }

    @Test
    fun contrastMath_matchesWcagReferenceValues() {
        assertEquals(0.0, AccentColors.relativeLuminance(0xFF000000.toInt()), 0.0001)
        assertEquals(1.0, AccentColors.relativeLuminance(0xFFFFFFFF.toInt()), 0.0001)
        assertEquals(21.0, AccentColors.contrastRatio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
        assertEquals(1.0, AccentColors.contrastRatio(0xFF2563EB.toInt(), 0xFF2563EB.toInt()), 0.0001)
    }

    @Test
    fun bestOnColor_picksReadableTextForBackground() {
        // Bright colours get dark text; dark colours get white text.
        assertEquals(AccentColors.LIGHT_ON_ACCENT_ARGB, AccentColors.bestOnColor(0xFFFFEB3B.toInt()))
        assertEquals(AccentColors.WHITE_ARGB, AccentColors.bestOnColor(0xFF1E3A8A.toInt()))
        assertEquals(AccentColors.DARK_ON_ACCENT_ARGB, AccentColors.bestOnColor(0xFFFF5A63.toInt(), AccentColors.DARK_ON_ACCENT_ARGB))
        assertEquals(AccentColors.WHITE_ARGB, AccentColors.bestOnColor(0xFF0B1F5B.toInt(), AccentColors.DARK_ON_ACCENT_ARGB))

        (AccentColors.presets.map { it.argb } + customColors).forEach { background ->
            val text = AccentColors.bestOnColor(background, AccentColors.DARK_ON_ACCENT_ARGB)
            assertTrue(AccentColors.contrastRatio(text, background) >= 4.5)
        }
    }

    @Test
    fun readableOn_lightBackground_darkensUntilReadableWhileKeepingHue() {
        (AccentColors.presets.map { it.argb } + customColors).forEach { argb ->
            val result = AccentColors.readableOn(argb, AccentColors.LIGHT_SURFACE_ARGB)
            assertTrue(
                "Expected readable accent for ${AccentColors.hex(argb)}",
                AccentColors.contrastRatio(result, AccentColors.LIGHT_SURFACE_ARGB) >=
                    AccentColors.MIN_ACCENT_CONTRAST - 0.001,
            )
            assertHueClose(argb, result)
        }
    }

    @Test
    fun readableOn_darkBackground_brightensOrDesaturatesUntilReadable() {
        val veryDarkSaturated = listOf(
            0xFF0000FF.toInt(),
            0xFF220044.toInt(),
            0xFF3B1E08.toInt(),
            0xFF333333.toInt(),
        )
        (AccentColors.presets.map { it.argb } + customColors + veryDarkSaturated).forEach { argb ->
            val result = AccentColors.readableOn(argb, AccentColors.DARK_SURFACE_ARGB)
            assertTrue(
                "Expected readable accent for ${AccentColors.hex(argb)}",
                AccentColors.contrastRatio(result, AccentColors.DARK_SURFACE_ARGB) >=
                    AccentColors.MIN_ACCENT_CONTRAST - 0.001,
            )
            assertTrue(
                AccentColors.relativeLuminance(result) > AccentColors.relativeLuminance(AccentColors.DARK_SURFACE_ARGB),
            )
        }
    }

    @Test
    fun readableOn_leavesAlreadyReadableColoursUntouched() {
        // Black on light and the brightened red on dark already clear 4.5:1.
        assertEquals(
            0xFF000000.toInt(),
            AccentColors.readableOn(0xFF000000.toInt(), AccentColors.LIGHT_SURFACE_ARGB),
        )
        val alreadyBright = AccentColors.readableOn(AccentColors.DEFAULT_ARGB, AccentColors.DARK_SURFACE_ARGB)
        assertEquals(alreadyBright, AccentColors.readableOn(alreadyBright, AccentColors.DARK_SURFACE_ARGB))
        assertEquals(
            0xFFFFFFFF.toInt(),
            AccentColors.readableOn(0xFFFFFFFF.toInt(), AccentColors.DARK_SURFACE_ARGB),
        )
    }

    private fun assertChannelClose(expected: Int, actual: Int, tolerance: Int = 2) {
        val channels = listOf(16, 8, 0)
        channels.forEach { shift ->
            val e = (expected shr shift) and 0xFF
            val a = (actual shr shift) and 0xFF
            assertTrue(
                "Channel ${shift} differs: expected ${AccentColors.hex(expected)}, got ${AccentColors.hex(actual)}",
                abs(e - a) <= tolerance,
            )
        }
    }

    private fun assertHueClose(original: Int, adjusted: Int) {
        val a = AccentColors.toHsv(original)
        val b = AccentColors.toHsv(adjusted)
        if (a.saturation < 0.05f) return // greys have no meaningful hue
        val rawDifference = abs(a.hue - b.hue)
        val difference = minOf(rawDifference, 360f - rawDifference)
        assertTrue(
            "Hue drifted from ${a.hue} to ${b.hue} for ${AccentColors.hex(original)}",
            difference <= 2f,
        )
    }
}
