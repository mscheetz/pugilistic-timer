package com.pugilistic.timer.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsRepositoryTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun emptyStore_emitsSpecDefaults() = runBlocking {
        val repository = SettingsRepository(context)

        val loaded = withTimeout(5_000L) { repository.settings.first() }

        assertEquals(AppSettings.Defaults, loaded)
        assertEquals(ThemeMode.SYSTEM, loaded.themeMode)
    }

    @Test
    fun save_roundTripsEveryFieldIncludingTheme() = runBlocking {
        val repository = SettingsRepository(context)
        val custom = AppSettings(
            roundSeconds = 300,
            warningSeconds = 20,
            countdownSeconds = 15,
            rounds = 8,
            breakSeconds = 45,
            themeMode = ThemeMode.DARK,
            accentColor = 0xFF2563EB.toInt(),
        )

        repository.save(custom)
        val loaded = withTimeout(5_000L) {
            repository.settings.first { it.roundSeconds == custom.roundSeconds }
        }

        assertEquals(custom, loaded)

        val withLightTheme = custom.copy(
            themeMode = ThemeMode.LIGHT,
            rounds = 3,
            accentColor = 0xFFDB2777.toInt(),
        )
        repository.save(withLightTheme)
        val reloaded = withTimeout(5_000L) {
            repository.settings.first { it.themeMode == ThemeMode.LIGHT }
        }
        assertEquals(withLightTheme, reloaded)
    }

    @Test
    fun save_normalizesValuesBeforePersisting() = runBlocking {
        val repository = SettingsRepository(context)

        repository.save(
            AppSettings(
                roundSeconds = 5,
                warningSeconds = 300,
                countdownSeconds = 999,
                rounds = 99,
                breakSeconds = 9_999,
            ),
        )

        val loaded = withTimeout(5_000L) {
            repository.settings.first { it.rounds == 30 }
        }

        assertEquals(15, loaded.roundSeconds)
        assertEquals(10, loaded.warningSeconds)
        assertEquals(60, loaded.countdownSeconds)
        assertEquals(30, loaded.rounds)
        assertEquals(600, loaded.breakSeconds)
    }
}
