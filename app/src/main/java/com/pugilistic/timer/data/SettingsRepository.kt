package com.pugilistic.timer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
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

    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { preferences -> preferences.toSettings() }
        .distinctUntilChanged()

    suspend fun save(settings: AppSettings) {
        val clean = settings.normalized()
        dataStore.edit { preferences ->
            preferences[Keys.ROUND_SECONDS] = clean.roundSeconds
            preferences[Keys.WARNING_SECONDS] = clean.warningSeconds
            preferences[Keys.COUNTDOWN_SECONDS] = clean.countdownSeconds
            preferences[Keys.ROUNDS] = clean.rounds
            preferences[Keys.BREAK_SECONDS] = clean.breakSeconds
            preferences[Keys.THEME_MODE] = clean.themeMode.storageKey
            preferences[Keys.ACCENT_COLOR] = clean.accentColor
        }
    }

    private fun Preferences.toSettings(): AppSettings = AppSettings(
        roundSeconds = this[Keys.ROUND_SECONDS] ?: AppSettings.Defaults.roundSeconds,
        warningSeconds = this[Keys.WARNING_SECONDS] ?: AppSettings.Defaults.warningSeconds,
        countdownSeconds = this[Keys.COUNTDOWN_SECONDS] ?: AppSettings.Defaults.countdownSeconds,
        rounds = this[Keys.ROUNDS] ?: AppSettings.Defaults.rounds,
        breakSeconds = this[Keys.BREAK_SECONDS] ?: AppSettings.Defaults.breakSeconds,
        themeMode = ThemeMode.fromStorage(this[Keys.THEME_MODE]),
        accentColor = this[Keys.ACCENT_COLOR] ?: AppSettings.Defaults.accentColor,
    ).normalized()

    private companion object {
        const val DATASTORE_NAME = "pugilistic_settings"
    }

    private object Keys {
        val ROUND_SECONDS = intPreferencesKey("round_seconds")
        val WARNING_SECONDS = intPreferencesKey("warning_seconds")
        val COUNTDOWN_SECONDS = intPreferencesKey("countdown_seconds")
        val ROUNDS = intPreferencesKey("rounds")
        val BREAK_SECONDS = intPreferencesKey("break_seconds")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = intPreferencesKey("accent_color")
    }
}
