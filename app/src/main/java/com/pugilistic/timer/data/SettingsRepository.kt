package com.pugilistic.timer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.pugilistic.timer.timer.WarningMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class SettingsRepository(context: Context) {

    // One repository lives in AppContainer for the lifetime of the process, so
    // a single DataStore instance per file is guaranteed (DataStore throws if
    // two active instances target the same file).
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = {
            context.applicationContext.preferencesDataStoreFile(DATASTORE_NAME)
        },
    )

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }

    val settings: Flow<AppSettings> = preferences
        .map { preferences -> preferences.toSettings() }
        .distinctUntilChanged()

    val savedConfigs: Flow<List<SavedTimerConfig>> = preferences
        .map { preferences -> SavedConfigCodec.decode(preferences[Keys.SAVED_CONFIGS]) }
        .distinctUntilChanged()

    suspend fun save(settings: AppSettings) {
        val clean = settings.normalized()
        dataStore.edit { preferences ->
            preferences[Keys.ROUND_SECONDS] = clean.roundSeconds
            preferences[Keys.WARNING_SECONDS] = clean.warningSeconds
            preferences[Keys.WARNING_MODE] = clean.warningMode.storageKey
            preferences[Keys.COUNTDOWN_SECONDS] = clean.countdownSeconds
            preferences[Keys.ROUNDS] = clean.rounds
            preferences[Keys.BREAK_SECONDS] = clean.breakSeconds
            preferences[Keys.THEME_MODE] = clean.themeMode.storageKey
            preferences[Keys.ACCENT_COLOR] = clean.accentColor
            preferences[Keys.SOUND_ENABLED] = clean.soundEnabled
            preferences[Keys.VIBRATION_ENABLED] = clean.vibrationEnabled
            preferences[Keys.SKIP_REST] = clean.skipRest
            preferences[Keys.ADVANCED_SETTINGS_ENABLED] = clean.advancedSettingsEnabled
        }
    }

    suspend fun saveConfigs(configs: List<SavedTimerConfig>) {
        val payload = SavedConfigCodec.encode(configs.map { it.normalized() })
        dataStore.edit { preferences ->
            preferences[Keys.SAVED_CONFIGS] = payload
        }
    }

    private fun Preferences.toSettings(): AppSettings = AppSettings(
        roundSeconds = this[Keys.ROUND_SECONDS] ?: AppSettings.Defaults.roundSeconds,
        warningSeconds = this[Keys.WARNING_SECONDS] ?: AppSettings.Defaults.warningSeconds,
        warningMode = WarningMode.fromStorage(this[Keys.WARNING_MODE]),
        countdownSeconds = this[Keys.COUNTDOWN_SECONDS] ?: AppSettings.Defaults.countdownSeconds,
        rounds = this[Keys.ROUNDS] ?: AppSettings.Defaults.rounds,
        breakSeconds = this[Keys.BREAK_SECONDS] ?: AppSettings.Defaults.breakSeconds,
        themeMode = ThemeMode.fromStorage(this[Keys.THEME_MODE]),
        accentColor = this[Keys.ACCENT_COLOR] ?: AppSettings.Defaults.accentColor,
        soundEnabled = this[Keys.SOUND_ENABLED] ?: AppSettings.Defaults.soundEnabled,
        vibrationEnabled = this[Keys.VIBRATION_ENABLED] ?: AppSettings.Defaults.vibrationEnabled,
        skipRest = this[Keys.SKIP_REST] ?: AppSettings.Defaults.skipRest,
        advancedSettingsEnabled = this[Keys.ADVANCED_SETTINGS_ENABLED]
            ?: AppSettings.Defaults.advancedSettingsEnabled,
    ).normalized()

    private companion object {
        const val DATASTORE_NAME = "pugilistic_settings"
    }

    private object Keys {
        val ROUND_SECONDS = intPreferencesKey("round_seconds")
        val WARNING_SECONDS = intPreferencesKey("warning_seconds")
        val WARNING_MODE = stringPreferencesKey("warning_mode")
        val COUNTDOWN_SECONDS = intPreferencesKey("countdown_seconds")
        val ROUNDS = intPreferencesKey("rounds")
        val BREAK_SECONDS = intPreferencesKey("break_seconds")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = intPreferencesKey("accent_color")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SKIP_REST = booleanPreferencesKey("skip_rest")
        val ADVANCED_SETTINGS_ENABLED = booleanPreferencesKey("advanced_settings_enabled")
        val SAVED_CONFIGS = stringPreferencesKey("saved_timer_configs")
    }
}
