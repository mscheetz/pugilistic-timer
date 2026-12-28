package com.pugilistic.timer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pugilistic.timer.AppContainer
import com.pugilistic.timer.data.AppSettings
import com.pugilistic.timer.data.SavedTimerConfig
import com.pugilistic.timer.data.ThemeMode
import com.pugilistic.timer.timer.TimerService
import com.pugilistic.timer.timer.TimerSnapshot
import com.pugilistic.timer.timer.WarningMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(private val container: AppContainer) : ViewModel(), TimerCallbacks {

    private val controller = container.timerController

    private val _settings = MutableStateFlow(AppSettings.Defaults)
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _savedConfigs = MutableStateFlow<List<SavedTimerConfig>>(emptyList())
    val savedConfigs: StateFlow<List<SavedTimerConfig>> = _savedConfigs.asStateFlow()

    val timerState: StateFlow<TimerSnapshot> = controller.state

    private var loadedStoredSettings = false
    private var hasLocalEdits = false
    private var loadedStoredConfigs = false
    private var hasLocalConfigEdits = false

    init {
        viewModelScope.launch {
            container.settingsRepository.settings.collect { stored ->
                // Only the first emission hydrates local state, and it must not
                // clobber a tap that happened before DataStore finished loading.
                // After that the optimistic local value is authoritative for
                // this process, so a slow disk write cannot undo quick taps.
                if (!loadedStoredSettings) {
                    loadedStoredSettings = true
                    if (!hasLocalEdits) {
                        _settings.value = stored
                        controller.updateIdleConfig(stored.toConfig())
                    }
                }
            }
        }
        viewModelScope.launch {
            container.settingsRepository.savedConfigs.collect { stored ->
                if (!loadedStoredConfigs) {
                    loadedStoredConfigs = true
                    if (!hasLocalConfigEdits) {
                        _savedConfigs.value = stored
                    }
                }
            }
        }
    }

    override fun startWorkout() {
        TimerService.start(container.appContext, _settings.value.toConfig())
    }

    override fun pauseWorkout() {
        controller.pause()
    }

    override fun resumeWorkout() {
        controller.resume()
    }

    override fun endWorkout() {
        controller.end()
    }

    override fun skipRest() {
        controller.skipRest()
    }

    override fun startNow() {
        controller.startNow()
    }

    override fun oneMoreRound() {
        TimerService.oneMoreRound(container.appContext)
    }

    override fun selectRoundPreset(seconds: Int) {
        updateSettings { it.copy(roundSeconds = seconds) }
    }

    override fun adjustRound(deltaSeconds: Int) {
        updateSettings { it.copy(roundSeconds = it.roundSeconds + deltaSeconds) }
    }

    override fun adjustWarning(deltaSeconds: Int) {
        updateSettings { it.copy(warningSeconds = it.warningSeconds + deltaSeconds) }
    }

    override fun adjustCountdown(deltaSeconds: Int) {
        updateSettings { it.copy(countdownSeconds = it.countdownSeconds + deltaSeconds) }
    }

    override fun adjustRounds(delta: Int) {
        updateSettings { it.copy(rounds = it.rounds + delta) }
    }

    override fun adjustBreak(deltaSeconds: Int) {
        updateSettings { it.copy(breakSeconds = it.breakSeconds + deltaSeconds) }
    }

    override fun resetDefaults() {
        updateSettings { current ->
            AppSettings.Defaults.copy(
                themeMode = current.themeMode,
                accentColor = current.accentColor,
                advancedSettingsEnabled = current.advancedSettingsEnabled,
            )
        }
    }

    override fun selectWarningMode(mode: WarningMode) {
        updateSettings { it.copy(warningMode = mode) }
    }

    override fun selectTheme(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    override fun selectAccentColor(argb: Int) {
        updateSettings { it.copy(accentColor = argb) }
    }

    override fun setSoundsEnabled(enabled: Boolean) {
        updateSettings { it.copy(soundEnabled = enabled) }
    }

    override fun setVibrationEnabled(enabled: Boolean) {
        updateSettings { it.copy(vibrationEnabled = enabled) }
    }

    override fun setSkipRest(enabled: Boolean) {
        updateSettings { it.copy(skipRest = enabled) }
    }

    override fun setAdvancedSettingsEnabled(enabled: Boolean) {
        updateSettings { it.copy(advancedSettingsEnabled = enabled) }
    }

    override fun saveCurrentConfig(name: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return

        val current = _savedConfigs.value
        val existing = current.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
        val saved = if (existing != null) {
            SavedTimerConfig.fromSettings(cleanName, _settings.value, existing.id)
        } else {
            SavedTimerConfig.fromSettings(cleanName, _settings.value)
        }
        val updated = if (existing != null) {
            current.map { if (it.id == existing.id) saved else it }
        } else {
            current + saved
        }
        persistConfigs(updated)
    }

    override fun applySavedConfig(id: String) {
        val config = _savedConfigs.value.firstOrNull { it.id == id } ?: return
        updateSettings { current -> config.applyTo(current) }
    }

    override fun deleteSavedConfig(id: String) {
        val current = _savedConfigs.value
        val updated = current.filterNot { it.id == id }
        if (updated == current) return
        persistConfigs(updated)
    }

    private fun persistConfigs(configs: List<SavedTimerConfig>) {
        hasLocalConfigEdits = true
        _savedConfigs.value = configs
        viewModelScope.launch {
            container.settingsRepository.saveConfigs(configs)
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val current = _settings.value
        val updated = transform(current).normalized()

        // Any explicit edit wins over a late-arriving stored snapshot. Before
        // hydration we persist even a no-op edit (for example Reset while the
        // local defaults already match), so the user's intent is not lost.
        hasLocalEdits = true
        if (updated == current && loadedStoredSettings) return

        _settings.value = updated
        controller.updateIdleConfig(updated.toConfig())
        viewModelScope.launch {
            container.settingsRepository.save(updated)
        }
    }

    companion object {
        /**
         * Explicit factory avoids AndroidViewModelFactory's static application
         * singleton, keeping the ViewModel bound to this process's container
         * (and making the graph straightforward to exercise in JVM tests).
         */
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(MainViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return MainViewModel(container) as T
                }
            }
    }
}
