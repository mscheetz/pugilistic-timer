package com.pugilistic.timer.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.pugilistic.timer.data.AccentColors
import com.pugilistic.timer.data.AppSettings
import com.pugilistic.timer.data.ThemeMode
import com.pugilistic.timer.timer.TimerSnapshot
import com.pugilistic.timer.timer.WorkoutConfig
import com.pugilistic.timer.timer.WorkoutTimer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * JVM-rendered Compose tests for the full timer screen: default values,
 * settings editing, theme menu, every workout phase, and the end-workout
 * confirmation. No emulator required.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimerScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private class FakeCallbacks(initialSettings: AppSettings = AppSettings.Defaults) : TimerCallbacks {
        var settings by mutableStateOf(initialSettings)
        val calls = mutableListOf<String>()

        override fun startWorkout() { calls += "start" }
        override fun pauseWorkout() { calls += "pause" }
        override fun resumeWorkout() { calls += "resume" }
        override fun endWorkout() { calls += "end" }

        override fun selectRoundPreset(seconds: Int) {
            calls += "roundPreset:$seconds"
            update { it.copy(roundSeconds = seconds) }
        }

        override fun adjustRound(deltaSeconds: Int) {
            calls += "roundDelta:$deltaSeconds"
            update { it.copy(roundSeconds = it.roundSeconds + deltaSeconds) }
        }

        override fun selectWarning(seconds: Int) {
            calls += "warning:$seconds"
            update { it.copy(warningSeconds = seconds) }
        }

        override fun adjustCountdown(deltaSeconds: Int) {
            calls += "countdownDelta:$deltaSeconds"
            update { it.copy(countdownSeconds = it.countdownSeconds + deltaSeconds) }
        }

        override fun adjustRounds(delta: Int) {
            calls += "roundsDelta:$delta"
            update { it.copy(rounds = it.rounds + delta) }
        }

        override fun adjustBreak(deltaSeconds: Int) {
            calls += "breakDelta:$deltaSeconds"
            update { it.copy(breakSeconds = it.breakSeconds + deltaSeconds) }
        }

        override fun resetDefaults() {
            calls += "resetDefaults"
            update {
                AppSettings.Defaults.copy(
                    themeMode = it.themeMode,
                    accentColor = it.accentColor,
                )
            }
        }

        override fun selectTheme(mode: ThemeMode) {
            calls += "theme:${mode.name}"
            update { it.copy(themeMode = mode) }
        }

        override fun selectAccentColor(argb: Int) {
            calls += "accent:${AccentColors.hex(argb)}"
            update { it.copy(accentColor = argb) }
        }

        private fun update(transform: (AppSettings) -> AppSettings) {
            settings = transform(settings).normalized()
        }
    }

    private fun setScreen(
        callbacks: FakeCallbacks = FakeCallbacks(),
        stateProvider: () -> TimerSnapshot = { TimerSnapshot() },
        followTheme: Boolean = false,
    ) {
        composeRule.setContent {
            val darkTheme = followTheme && callbacks.settings.themeMode == ThemeMode.DARK
            PugilisticTheme(
                darkTheme = darkTheme,
                accentColor = callbacks.settings.accentColor,
            ) {
                TimerScreen(
                    settings = callbacks.settings,
                    state = stateProvider(),
                    callbacks = callbacks,
                )
            }
        }
    }

    private fun startedTimer(
        config: WorkoutConfig = WorkoutConfig(),
        countdownSeconds: Int? = null,
    ): WorkoutTimer {
        val timer = WorkoutTimer()
        timer.start(
            if (countdownSeconds == null) config else config.copy(countdownSeconds = countdownSeconds),
            now = 0L,
        )
        return timer
    }

    @Test
    fun idleScreen_showsSpecDefaults() {
        setScreen()

        composeRule.onNodeWithText("READY TO TRAIN").assertIsDisplayed()
        composeRule.onNodeWithText("START WORKOUT").assertIsDisplayed()
        composeRule.onNodeWithText("5 rounds · 1:00 rest · 0:10 countdown").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(
            "Round length 3:00. 5 rounds, 1:00 rest, 0:10 countdown.",
        ).assertExists()

        // 3:00 appears once in the settings header and once on its preset chip.
        composeRule.onAllNodesWithText("3:00").assertCountEquals(2)
        // 5:00 is offered as the second round preset.
        composeRule.onAllNodesWithText("5:00").assertCountEquals(1)

        composeRule.onNodeWithText("WORKOUT SETTINGS").assertExists()
        composeRule.onNodeWithText("Round timer").assertExists()
        composeRule.onNodeWithText("Rounds").assertExists()
        composeRule.onNodeWithText("Rest between rounds").assertExists()
        composeRule.onNodeWithText("Warning backoff").assertExists()
        composeRule.onNodeWithText("Start countdown").assertExists()
        composeRule.onNodeWithContentDescription("Theme: System default. Tap to change.").assertExists()
        composeRule.onNodeWithContentDescription("Accent color: Red. Tap to change.").assertExists()
        composeRule.onNodeWithContentDescription("Enter full screen").assertDoesNotExist()
    }

    @Test
    fun idleScreen_startButtonInvokesStart() {
        val callbacks = FakeCallbacks()
        setScreen(callbacks)

        composeRule.onNodeWithText("START WORKOUT").performClick()

        assertEquals(listOf("start"), callbacks.calls)
    }

    @Test
    fun roundSettings_presetStepperAndResetUpdatePreview() {
        val callbacks = FakeCallbacks()
        setScreen(callbacks)

        composeRule.onNodeWithText("5:00").performScrollTo().performClick()
        composeRule.onAllNodesWithText("5:00").assertCountEquals(2)

        composeRule.onNodeWithContentDescription("Increase round timer by 15 seconds")
            .performScrollTo()
            .performClick()
        composeRule.onAllNodesWithText("5:15").assertCountEquals(1)

        composeRule.onNodeWithContentDescription("Decrease round timer by 15 seconds")
            .performScrollTo()
            .performClick()
        composeRule.onAllNodesWithText("5:00").assertCountEquals(2)

        composeRule.onNodeWithContentDescription("Reset workout settings to defaults")
            .performScrollTo()
            .performClick()
        composeRule.onAllNodesWithText("3:00").assertCountEquals(2)

        assertEquals(
            listOf("roundPreset:300", "roundDelta:15", "roundDelta:-15", "resetDefaults"),
            callbacks.calls,
        )
    }

    @Test
    fun otherSettings_roundsRestWarningAndCountdownUpdatePreview() {
        val callbacks = FakeCallbacks()
        setScreen(callbacks)

        composeRule.onNodeWithContentDescription("Increase rounds by one")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("6 rounds · 1:00 rest · 0:10 countdown").assertExists()

        composeRule.onNodeWithContentDescription("Decrease rounds by one").performClick()
        composeRule.onNodeWithContentDescription("Decrease rounds by one").performClick()
        composeRule.onNodeWithText("4 rounds · 1:00 rest · 0:10 countdown").assertExists()

        composeRule.onNodeWithText("15s").performScrollTo().performClick()
        composeRule.onAllNodesWithText("15s").assertCountEquals(2)

        composeRule.onNodeWithContentDescription("Increase rest between rounds by 15 seconds")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("4 rounds · 1:15 rest · 0:10 countdown").assertExists()
        composeRule.onAllNodesWithText("1:15").assertCountEquals(1)

        composeRule.onNodeWithContentDescription("Decrease start countdown by 5 seconds")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("4 rounds · 1:15 rest · 0:05 countdown").assertExists()

        composeRule.onNodeWithContentDescription("Decrease start countdown by 5 seconds")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("4 rounds · 1:15 rest · no countdown").assertExists()
        composeRule.onAllNodesWithText("0:00").assertCountEquals(1)

        assertEquals(
            listOf(
                "roundsDelta:1",
                "roundsDelta:-1",
                "roundsDelta:-1",
                "warning:15",
                "breakDelta:15",
                "countdownDelta:-5",
                "countdownDelta:-5",
            ),
            callbacks.calls,
        )
    }

    @Test
    fun settings_boundaryControlsAreDisabled() {
        val callbacks = FakeCallbacks(
            AppSettings(
                roundSeconds = 15,
                warningSeconds = 10,
                countdownSeconds = 0,
                rounds = 1,
                breakSeconds = 0,
            ),
        )
        setScreen(callbacks)

        composeRule.onNodeWithText("1 round · no rest · no countdown").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Decrease round timer by 15 seconds")
            .performScrollTo()
            .assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Decrease rounds by one")
            .performScrollTo()
            .assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Decrease rest between rounds by 15 seconds")
            .performScrollTo()
            .assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Decrease start countdown by 5 seconds")
            .performScrollTo()
            .assertIsNotEnabled()
        // A 15-second round can only use 5s or 10s of warning backoff.
        composeRule.onNodeWithText("15s").performScrollTo().assertIsNotEnabled()

        composeRule.onNodeWithContentDescription("Increase rounds by one").performClick()
        composeRule.onNodeWithText("2 rounds · no rest · no countdown").assertExists()
        assertEquals(listOf("roundsDelta:1"), callbacks.calls)
    }

    @Test
    fun themeMenu_switchesBetweenSystemLightAndDark() {
        val callbacks = FakeCallbacks()
        setScreen(callbacks, followTheme = true)

        composeRule.onNodeWithContentDescription("Theme: System default. Tap to change.").performClick()
        composeRule.onNodeWithText("System default").assertIsDisplayed()
        composeRule.onNodeWithText("Light").assertIsDisplayed()
        composeRule.onNodeWithText("Dark").assertIsDisplayed().performClick()

        composeRule.onNodeWithContentDescription("Theme: Dark. Tap to change.").assertExists()

        composeRule.onNodeWithContentDescription("Theme: Dark. Tap to change.").performClick()
        composeRule.onNodeWithText("Light").performClick()
        composeRule.onNodeWithContentDescription("Theme: Light. Tap to change.").assertExists()

        assertEquals(listOf("theme:DARK", "theme:LIGHT"), callbacks.calls)
    }

    @Test
    fun countdownScreen_showsGetReadyAndHidesSettings() {
        val callbacks = FakeCallbacks()
        val timer = startedTimer()
        setScreen(callbacks, stateProvider = { timer.snapshot })

        composeRule.onNodeWithText("GET READY").assertIsDisplayed()
        composeRule.onNodeWithText("First round starts at the bell").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Get ready. 0:10 until Round 1.").assertExists()
        composeRule.onNodeWithText("WORKOUT SETTINGS").assertDoesNotExist()

        composeRule.onNodeWithText("PAUSE").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("END").assertIsDisplayed()
        assertEquals(listOf("pause"), callbacks.calls)
    }

    @Test
    fun roundScreen_showsClapperCountdownThenFinalSeconds() {
        val callbacks = FakeCallbacks()
        val timer = startedTimer(countdownSeconds = 0)
        var snapshot by mutableStateOf(timer.snapshot)
        setScreen(callbacks, stateProvider = { snapshot })

        composeRule.onNodeWithText("ROUND 1 OF 5").assertIsDisplayed()
        composeRule.onNodeWithText("Clapper in 2:50").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Round 1 of 5. 3:00 remaining.").assertExists()
        composeRule.onNodeWithText("WORKOUT SETTINGS").assertDoesNotExist()

        composeRule.runOnIdle {
            timer.tick(170_000L) // 10 seconds left, clapper has fired
            snapshot = timer.snapshot
        }

        composeRule.onNodeWithText("Final seconds · hold your form").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Round 1 of 5. 0:10 remaining.").assertExists()

        composeRule.onNodeWithText("PAUSE").performClick()
        assertEquals(listOf("pause"), callbacks.calls)
    }

    @Test
    fun pausedScreen_showsPausedStateAndResume() {
        val callbacks = FakeCallbacks()
        val timer = startedTimer(
            WorkoutConfig(
                roundSeconds = 30,
                warningSeconds = 10,
                countdownSeconds = 0,
                rounds = 2,
                breakSeconds = 20,
            ),
        )
        timer.tick(10_000L)
        timer.pause(12_000L)
        setScreen(callbacks, stateProvider = { timer.snapshot })

        composeRule.onNodeWithText("PAUSED").assertIsDisplayed()
        composeRule.onNodeWithText("Round 1 of 2 paused").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Round 1 of 2. 0:18 remaining. Paused.").assertExists()
        composeRule.onNodeWithText("PAUSE").assertDoesNotExist()

        composeRule.onNodeWithText("RESUME").assertIsDisplayed().performClick()
        assertEquals(listOf("resume"), callbacks.calls)
    }

    @Test
    fun breakScreen_showsRestAndNextRound() {
        val callbacks = FakeCallbacks()
        val timer = startedTimer(countdownSeconds = 0)
        timer.tick(180_000L) // round 1 ends, one-minute break starts
        setScreen(callbacks, stateProvider = { timer.snapshot })

        composeRule.onNodeWithText("REST").assertIsDisplayed()
        composeRule.onNodeWithText("Next: Round 2 of 5").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Rest. 1:00 until Round 2 of 5.").assertExists()
        composeRule.onNodeWithText("PAUSE").assertIsDisplayed()
    }

    @Test
    fun endButton_requiresConfirmation() {
        val callbacks = FakeCallbacks()
        val timer = startedTimer(countdownSeconds = 0)
        setScreen(callbacks, stateProvider = { timer.snapshot })

        composeRule.onNodeWithText("END").performClick()
        composeRule.onNodeWithText("End this workout?").assertIsDisplayed()

        composeRule.onNodeWithText("KEEP GOING").performClick()
        composeRule.onNodeWithText("End this workout?").assertDoesNotExist()
        assertEquals(emptyList<String>(), callbacks.calls)

        composeRule.onNodeWithText("END").performClick()
        composeRule.onNodeWithText("END WORKOUT").performClick()
        composeRule.onNodeWithText("End this workout?").assertDoesNotExist()
        assertEquals(listOf("end"), callbacks.calls)
    }

    @Test
    fun finishedScreen_showsCompletionActions() {
        val callbacks = FakeCallbacks()
        val timer = startedTimer(
            WorkoutConfig(
                roundSeconds = 15,
                warningSeconds = 5,
                countdownSeconds = 0,
                rounds = 2,
                breakSeconds = 10,
            ),
        )
        timer.tick(100_000L)
        setScreen(callbacks, stateProvider = { timer.snapshot })

        composeRule.onNodeWithText("WORKOUT COMPLETE").assertIsDisplayed()
        composeRule.onNodeWithText("2 rounds in the books. Nice work.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Workout complete. 2 rounds finished.").assertExists()
        composeRule.onNodeWithText("WORKOUT SETTINGS").assertDoesNotExist()

        composeRule.onNodeWithText("GO AGAIN").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("ADJUST SETTINGS").assertIsDisplayed().performClick()

        assertEquals(listOf("start", "end"), callbacks.calls)
    }

    @Test
    fun manyRounds_stillShowExactRoundInBadge() {
        val callbacks = FakeCallbacks()
        val config = WorkoutConfig(roundSeconds = 15, warningSeconds = 5, countdownSeconds = 0, rounds = 30, breakSeconds = 0)
        val timer = startedTimer(config)
        // Advance into round 12: each round is 15s with no breaks, so 11 complete rounds = 165s.
        timer.tick(165_000L)
        setScreen(callbacks, stateProvider = { timer.snapshot })

        composeRule.onNodeWithText("ROUND 12 OF 30").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Round 12 of 30. 0:15 remaining.").assertExists()
        composeRule.onNodeWithText("Clapper in 0:10").assertIsDisplayed()
    }

    @Test
    fun accentPicker_appliesPresetAndResetToRed() {
        val callbacks = FakeCallbacks()
        setScreen(callbacks, followTheme = true)

        composeRule.onNodeWithContentDescription("Accent color: Red. Tap to change.").performClick()
        composeRule.onNodeWithText("Accent color").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Red accent").assertIsSelected()

        composeRule.onNodeWithContentDescription("Blue accent").performClick()
        composeRule.onNodeWithText("DONE").performClick()

        composeRule.onNodeWithContentDescription("Accent color: Blue. Tap to change.").assertExists()
        assertEquals(listOf("accent:#2563EB"), callbacks.calls)

        // Reopen: Blue is selected; resetting returns to the original red default.
        composeRule.onNodeWithContentDescription("Accent color: Blue. Tap to change.").performClick()
        composeRule.onNodeWithContentDescription("Blue accent").assertIsSelected()
        composeRule.onNodeWithText("RESET TO RED").performClick()
        composeRule.onNodeWithText("DONE").performClick()

        composeRule.onNodeWithContentDescription("Accent color: Red. Tap to change.").assertExists()
        assertEquals(listOf("accent:#2563EB", "accent:#D7263D"), callbacks.calls)
    }

    @Test
    fun accentPicker_cancelDiscardsDraftSelection() {
        val callbacks = FakeCallbacks()
        setScreen(callbacks, followTheme = true)

        composeRule.onNodeWithContentDescription("Accent color: Red. Tap to change.").performClick()
        composeRule.onNodeWithContentDescription("Purple accent").performClick()
        composeRule.onNodeWithText("CANCEL").performClick()

        composeRule.onNodeWithContentDescription("Accent color: Red. Tap to change.").assertExists()
        assertEquals(emptyList<String>(), callbacks.calls)

        composeRule.onNodeWithContentDescription("Accent color: Red. Tap to change.").performClick()
        composeRule.onNodeWithContentDescription("Red accent").assertIsSelected()
    }

    @Test
    fun accentPicker_customHueSliderUpdatesAccent() {
        val callbacks = FakeCallbacks()
        setScreen(callbacks, followTheme = true)

        composeRule.onNodeWithContentDescription("Accent color: Red. Tap to change.").performClick()
        composeRule.onNodeWithContentDescription("Saturation and brightness").assertExists()
        composeRule.onNodeWithContentDescription("Hue")
            .performSemanticsAction(SemanticsActions.SetProgress) { setProgress ->
                setProgress(120f)
            }

        val base = AccentColors.toHsv(AccentColors.DEFAULT_ARGB)
        val expected = AccentColors.hsvToArgb(120f, base.saturation, base.value)
        composeRule.onNodeWithText("Custom").assertIsDisplayed()
        composeRule.onNodeWithText(AccentColors.hex(expected)).assertIsDisplayed()

        composeRule.onNodeWithText("DONE").performClick()
        composeRule.onNodeWithContentDescription("Accent color: Custom. Tap to change.").assertExists()
        assertEquals(listOf("accent:${AccentColors.hex(expected)}"), callbacks.calls)
    }

    @Test
    fun fullscreen_showsAllControlsAndRestoresToCard() {
        val callbacks = FakeCallbacks()
        val timer = startedTimer(countdownSeconds = 0)
        setScreen(callbacks, stateProvider = { timer.snapshot })

        composeRule.onNodeWithText("PUGILISTIC").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Enter full screen").performClick()

        // Full screen: no app chrome or settings, but timer and all three controls.
        composeRule.onNodeWithText("RESTORE SIZE").assertIsDisplayed()
        composeRule.onNodeWithText("PAUSE").assertIsDisplayed()
        composeRule.onNodeWithText("END").assertIsDisplayed()
        composeRule.onNodeWithText("ROUND 1 OF 5").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Round 1 of 5. 3:00 remaining.").assertExists()
        composeRule.onNodeWithText("PUGILISTIC").assertDoesNotExist()
        composeRule.onNodeWithText("WORKOUT SETTINGS").assertDoesNotExist()

        composeRule.onNodeWithText("PAUSE").performClick()
        composeRule.onNodeWithText("END").performClick()
        composeRule.onNodeWithText("End this workout?").assertIsDisplayed()
        composeRule.onNodeWithText("KEEP GOING").performClick()
        composeRule.onNodeWithText("End this workout?").assertDoesNotExist()
        composeRule.onNodeWithText("END").performClick()
        composeRule.onNodeWithText("END WORKOUT").performClick()

        // Restore size returns to the regular hero card.
        composeRule.onNodeWithContentDescription("Restore timer size").performClick()
        composeRule.onNodeWithText("RESTORE SIZE").assertDoesNotExist()
        composeRule.onNodeWithText("PUGILISTIC").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Enter full screen").assertExists()
        assertEquals(listOf("pause", "end"), callbacks.calls)
    }
}
