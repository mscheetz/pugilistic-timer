package com.pugilistic.timer.data

import com.pugilistic.timer.timer.WarningMode
import com.pugilistic.timer.timer.WorkoutConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {

    @Test
    fun defaults_matchTheProductSpec() {
        val defaults = AppSettings.Defaults

        assertEquals(180, defaults.roundSeconds)
        assertEquals(10, defaults.warningSeconds)
        assertEquals(10, defaults.countdownSeconds)
        assertEquals(5, defaults.rounds)
        assertEquals(60, defaults.breakSeconds)
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(AccentColors.DEFAULT_ARGB, defaults.accentColor)
        assertEquals("Red", AccentColors.displayName(defaults.accentColor))
        assertEquals(WarningMode.END_OF_ROUND, defaults.warningMode)
        assertEquals(false, defaults.advancedSettingsEnabled)
    }

    @Test
    fun accentColor_isForcedOpaqueWhenNormalized() {
        val transparentBlue = AppSettings(accentColor = 0x002563EB)
        val normalized = transparentBlue.normalized()

        assertEquals(0xFF2563EB.toInt(), normalized.accentColor)
        assertEquals("Blue", AccentColors.displayName(normalized.accentColor))
    }

    @Test
    fun roundPresets_includeThreeAndFiveMinutes() {
        assertEquals(listOf(180, 300), AppSettings.ROUND_PRESETS_SECONDS)
    }

    @Test
    fun toConfig_matchesSettingsAndIsSanitized() {
        val settings = AppSettings(
            roundSeconds = 300,
            warningSeconds = 15,
            warningMode = WarningMode.INTERVAL,
            countdownSeconds = 20,
            rounds = 8,
            breakSeconds = 45,
            advancedSettingsEnabled = true,
        )

        assertEquals(
            WorkoutConfig(
                roundSeconds = 300,
                warningSeconds = 15,
                warningMode = WarningMode.INTERVAL,
                countdownSeconds = 20,
                rounds = 8,
                breakSeconds = 45,
            ),
            settings.toConfig(),
        )

        val wild = AppSettings(
            roundSeconds = 5,
            warningSeconds = 120,
            countdownSeconds = 500,
            rounds = 99,
            breakSeconds = 9_999,
        ).normalized()

        assertEquals(15, wild.roundSeconds)
        assertEquals(10, wild.warningSeconds)
        assertEquals(500, wild.countdownSeconds)
        assertEquals(99, wild.rounds)
        assertEquals(9_999, wild.breakSeconds)
        // Normalising settings never changes the chosen theme.
        assertEquals(ThemeMode.SYSTEM, wild.themeMode)
    }

    @Test
    fun shrinkingRound_clampsWarningToKeepGapBeforeBell() {
        val settings = AppSettings(roundSeconds = 15, warningSeconds = 30).normalized()

        assertEquals(15, settings.roundSeconds)
        assertEquals(10, settings.warningSeconds)
    }

    @Test
    fun normalizingValidSettings_isIdentity() {
        val settings = AppSettings(
            roundSeconds = 180,
            warningSeconds = 10,
            countdownSeconds = 10,
            rounds = 5,
            breakSeconds = 60,
            themeMode = ThemeMode.DARK,
            accentColor = 0xFF2563EB.toInt(),
        )

        assertEquals(settings, settings.normalized())
    }

    @Test
    fun themeMode_storageKeysRoundTrip() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, ThemeMode.fromStorage(mode.storageKey))
        }
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("neon"))
        assertTrue(ThemeMode.entries.map { it.storageKey }.containsAll(listOf("system", "light", "dark")))
    }
}
