package com.pugilistic.timer.data

import com.pugilistic.timer.timer.WarningMode
import com.pugilistic.timer.timer.WorkoutConfig

enum class ThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == value } ?: SYSTEM
    }
}

/** User preferences persisted across launches. Defaults match the original spec. */
data class AppSettings(
    val roundSeconds: Int = WorkoutConfig.DEFAULT_ROUND_SECONDS,
    val warningSeconds: Int = WorkoutConfig.DEFAULT_WARNING_SECONDS,
    val warningMode: WarningMode = WarningMode.END_OF_ROUND,
    val countdownSeconds: Int = WorkoutConfig.DEFAULT_COUNTDOWN_SECONDS,
    val rounds: Int = WorkoutConfig.DEFAULT_ROUNDS,
    val breakSeconds: Int = WorkoutConfig.DEFAULT_BREAK_SECONDS,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** User-selectable in-app accent colour; red by default. */
    val accentColor: Int = AccentColors.DEFAULT_ARGB,
    /** Whether bell/clapper sound cues play; on by default. */
    val soundEnabled: Boolean = true,
    /** Whether the device vibrates on sound cues; off by default. */
    val vibrationEnabled: Boolean = false,
    /** Skip rest between rounds entirely; off by default. */
    val skipRest: Boolean = false,
    /** Reveals granular time pickers and interval-backoff controls. */
    val advancedSettingsEnabled: Boolean = false,
) {
    fun toConfig(): WorkoutConfig = WorkoutConfig(
        roundSeconds = roundSeconds,
        warningSeconds = warningSeconds,
        warningMode = warningMode,
        countdownSeconds = countdownSeconds,
        rounds = rounds,
        breakSeconds = breakSeconds,
        soundEnabled = soundEnabled,
        vibrationEnabled = vibrationEnabled,
        skipRest = skipRest,
    ).sanitized()

    /** Clamps values and re-applies dependent limits (e.g. warning < round). */
    fun normalized(): AppSettings {
        val config = toConfig()
        return copy(
            roundSeconds = config.roundSeconds,
            warningSeconds = config.warningSeconds,
            warningMode = config.warningMode,
            countdownSeconds = config.countdownSeconds,
            rounds = config.rounds,
            breakSeconds = config.breakSeconds,
            accentColor = AccentColors.normalize(accentColor),
            soundEnabled = config.soundEnabled,
            vibrationEnabled = config.vibrationEnabled,
            // The Skip rest setting was removed; 0:00 rest is the supported way.
            skipRest = false,
            advancedSettingsEnabled = advancedSettingsEnabled,
        )
    }

    companion object {
        val Defaults = AppSettings()
        const val ROUND_STEP_SECONDS = 15
        const val WARNING_STEP_SECONDS = 5
        const val COUNTDOWN_STEP_SECONDS = 5
        const val BREAK_STEP_SECONDS = 15
        val ROUND_PRESETS_SECONDS = listOf(180, 300)
    }
}
