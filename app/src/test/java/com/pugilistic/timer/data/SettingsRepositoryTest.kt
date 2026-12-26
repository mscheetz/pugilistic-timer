package com.pugilistic.timer.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.pugilistic.timer.timer.WarningMode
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
            warningMode = WarningMode.INTERVAL,
            countdownSeconds = 15,
            rounds = 8,
            breakSeconds = 45,
            themeMode = ThemeMode.DARK,
            accentColor = 0xFF2563EB.toInt(),
            soundEnabled = false,
            vibrationEnabled = true,
            advancedSettingsEnabled = true,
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
            repository.settings.first { it.rounds == 99 }
        }

        assertEquals(15, loaded.roundSeconds)
        assertEquals(10, loaded.warningSeconds)
        assertEquals(999, loaded.countdownSeconds)
        assertEquals(99, loaded.rounds)
        assertEquals(9_999, loaded.breakSeconds)
    }

    @Test
    fun savedConfigs_roundTripAndUpdateIncludingColor() = runBlocking {
        val repository = SettingsRepository(context)
        val first = SavedTimerConfig(
            id = "config-1",
            name = "Sparring",
            roundSeconds = 300,
            warningSeconds = 15,
            warningMode = WarningMode.INTERVAL,
            countdownSeconds = 20,
            rounds = 8,
            breakSeconds = 45,
            accentColor = 0xFF2563EB.toInt(),
            soundEnabled = false,
            vibrationEnabled = true,
        )
        val second = SavedTimerConfig(
            id = "config-2",
            name = "Conditioning",
            roundSeconds = 60,
            warningSeconds = 5,
            countdownSeconds = 0,
            rounds = 12,
            breakSeconds = 15,
            accentColor = 0xFF16A34A.toInt(),
        )

        repository.saveConfigs(listOf(first, second))
        val loaded = withTimeout(5_000L) {
            repository.savedConfigs.first { it.size == 2 }
        }
        assertEquals(listOf(first, second), loaded)

        repository.saveConfigs(listOf(second))
        val afterDelete = withTimeout(5_000L) {
            repository.savedConfigs.first { it.size == 1 }
        }
        assertEquals(listOf(second), afterDelete)
    }

    @Test
    fun savedConfigs_normalizeValuesAndIgnoreMalformedPayloads() = runBlocking {
        val repository = SettingsRepository(context)
        repository.saveConfigs(
            listOf(
                SavedTimerConfig(
                    id = "wild",
                    name = "  Wild  ",
                    roundSeconds = 5,
                    warningSeconds = 300,
                    countdownSeconds = 999,
                    rounds = 99,
                    breakSeconds = 9_999,
                    accentColor = 0x002563EB,
                ),
            ),
        )
        val loaded = withTimeout(5_000L) {
            repository.savedConfigs.first { it.size == 1 }
        }.single()

        assertEquals("Wild", loaded.name)
        assertEquals(15, loaded.roundSeconds)
        assertEquals(10, loaded.warningSeconds)
        assertEquals(999, loaded.countdownSeconds)
        assertEquals(99, loaded.rounds)
        assertEquals(9_999, loaded.breakSeconds)
        assertEquals(0xFF2563EB.toInt(), loaded.accentColor)

        assertEquals(emptyList<SavedTimerConfig>(), SavedConfigCodec.decode("not json"))
        assertEquals(emptyList<SavedTimerConfig>(), SavedConfigCodec.decode(null))
    }
}
