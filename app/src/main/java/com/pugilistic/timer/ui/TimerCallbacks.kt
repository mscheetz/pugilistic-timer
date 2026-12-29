package com.pugilistic.timer.ui

import com.pugilistic.timer.data.ThemeMode
import com.pugilistic.timer.timer.WarningMode

/** User intents emitted by the timer UI. Implemented by MainViewModel. */
interface TimerCallbacks {
    fun startWorkout()
    fun pauseWorkout()
    fun resumeWorkout()
    fun endWorkout()
    fun skipRest()
    fun startNow()
    fun oneMoreRound()

    fun selectRoundPreset(seconds: Int)
    fun adjustRound(deltaSeconds: Int)
    fun adjustWarning(deltaSeconds: Int)
    fun adjustCountdown(deltaSeconds: Int)
    fun adjustRounds(delta: Int)
    fun adjustBreak(deltaSeconds: Int)
    fun resetDefaults()
    fun selectTheme(mode: ThemeMode)
    fun selectAccentColor(argb: Int)
    fun selectWarningMode(mode: WarningMode)

    fun setSoundsEnabled(enabled: Boolean)
    fun setVibrationEnabled(enabled: Boolean)
    fun setSkipRest(enabled: Boolean)
    fun setAdvancedSettingsEnabled(enabled: Boolean)

    fun saveCurrentConfig(name: String)
    fun applySavedConfig(id: String)
    fun deleteSavedConfig(id: String)
}
