package com.pugilistic.timer.data

import com.pugilistic.timer.timer.WarningMode
import java.util.UUID

/**
 * A named, reusable snapshot of the workout configuration. Appearance-only
 * preferences (the light/dark theme mode) are intentionally not part of a
 * saved timer; the accent colour is included because it is one of the saved
 * fields.
 */
data class SavedTimerConfig(
    val id: String,
    val name: String,
    val roundSeconds: Int,
    val warningSeconds: Int,
    val warningMode: WarningMode = WarningMode.END_OF_ROUND,
    val countdownSeconds: Int,
    val rounds: Int,
    val breakSeconds: Int,
    val accentColor: Int,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = false,
    val skipRest: Boolean = false,
) {
    fun normalized(): SavedTimerConfig {
        val clean = AppSettings(
            roundSeconds = roundSeconds,
            warningSeconds = warningSeconds,
            warningMode = warningMode,
            countdownSeconds = countdownSeconds,
            rounds = rounds,
            breakSeconds = breakSeconds,
            accentColor = accentColor,
            soundEnabled = soundEnabled,
            vibrationEnabled = vibrationEnabled,
            skipRest = skipRest,
        ).normalized()
        return copy(
            name = name.trim(),
            roundSeconds = clean.roundSeconds,
            warningSeconds = clean.warningSeconds,
            warningMode = clean.warningMode,
            countdownSeconds = clean.countdownSeconds,
            rounds = clean.rounds,
            breakSeconds = clean.breakSeconds,
            accentColor = clean.accentColor,
            soundEnabled = clean.soundEnabled,
            vibrationEnabled = clean.vibrationEnabled,
            // The Skip rest setting was removed; 0:00 rest is the supported way.
            skipRest = false,
        )
    }

    /** Applies the saved workout values while retaining the current theme mode. */
    fun applyTo(current: AppSettings): AppSettings = AppSettings(
        roundSeconds = roundSeconds,
        warningSeconds = warningSeconds,
        warningMode = warningMode,
        countdownSeconds = countdownSeconds,
        rounds = rounds,
        breakSeconds = breakSeconds,
        themeMode = current.themeMode,
        accentColor = accentColor,
        soundEnabled = soundEnabled,
        vibrationEnabled = vibrationEnabled,
        skipRest = skipRest,
        advancedSettingsEnabled = current.advancedSettingsEnabled,
    ).normalized()

    companion object {
        fun fromSettings(
            name: String,
            settings: AppSettings,
            id: String = UUID.randomUUID().toString(),
        ): SavedTimerConfig = SavedTimerConfig(
            id = id,
            name = name.trim(),
            roundSeconds = settings.roundSeconds,
            warningSeconds = settings.warningSeconds,
            warningMode = settings.warningMode,
            countdownSeconds = settings.countdownSeconds,
            rounds = settings.rounds,
            breakSeconds = settings.breakSeconds,
            accentColor = settings.accentColor,
            soundEnabled = settings.soundEnabled,
            vibrationEnabled = settings.vibrationEnabled,
            skipRest = settings.skipRest,
        ).normalized()
    }
}
