package com.pugilistic.timer.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TimerControllerTest {

    private class RecordingSoundPlayer : SoundPlayer {
        val bellStrikes = mutableListOf<Int>()
        val clapperStrikes = mutableListOf<Int>()
        var silenceCount = 0

        override fun playBell(strikes: Int) {
            bellStrikes += strikes
        }

        override fun playClapper(strikes: Int) {
            clapperStrikes += strikes
        }

        override fun silence() {
            silenceCount += 1
        }

        override fun release() = Unit
    }

    private class RecordingHaptics : Haptics {
        val bellStrikes = mutableListOf<Int>()
        val clapperStrikes = mutableListOf<Int>()
        var cancelCount = 0

        override fun playBell(strikes: Int) {
            bellStrikes += strikes
        }

        override fun playClapper(strikes: Int) {
            clapperStrikes += strikes
        }

        override fun cancel() {
            cancelCount += 1
        }
    }

    @Test
    fun defaultsPlaySoundsWithoutVibration() {
        val sound = RecordingSoundPlayer()
        val haptics = RecordingHaptics()
        val controller = TimerController(sound, haptics)
        controller.start(
            WorkoutConfig(
                roundSeconds = 30,
                warningSeconds = 10,
                countdownSeconds = 0,
                rounds = 1,
                breakSeconds = 0,
            ),
        )

        assertEquals(listOf(1), sound.bellStrikes)
        assertEquals(emptyList<Int>(), sound.clapperStrikes)
        assertEquals(emptyList<Int>(), haptics.bellStrikes)
        assertEquals(emptyList<Int>(), haptics.clapperStrikes)
        controller.end()
    }

    @Test
    fun soundOffAndVibrationOnMuteSoundButKeepHaptics() {
        val sound = RecordingSoundPlayer()
        val haptics = RecordingHaptics()
        val controller = TimerController(sound, haptics, clock = { 0L })
        controller.start(
            WorkoutConfig(
                roundSeconds = 30,
                warningSeconds = 10,
                countdownSeconds = 0,
                rounds = 1,
                breakSeconds = 0,
                soundEnabled = false,
                vibrationEnabled = true,
            ),
        )
        controller.tickOnlyForTest(now = 20_000L)

        assertEquals(emptyList<Int>(), sound.bellStrikes)
        assertEquals(emptyList<Int>(), sound.clapperStrikes)
        assertEquals(listOf(1), haptics.bellStrikes)
        assertEquals(listOf(2), haptics.clapperStrikes)
        controller.end()
    }

    @Test
    fun vibrationStrikeCountsMatchEachCueSequence() {
        val sound = RecordingSoundPlayer()
        val haptics = RecordingHaptics()
        val controller = TimerController(sound, haptics, clock = { 0L })
        controller.start(
            WorkoutConfig(
                roundSeconds = 15,
                warningSeconds = 5,
                countdownSeconds = 0,
                rounds = 2,
                breakSeconds = 0,
                soundEnabled = false,
                vibrationEnabled = true,
            ),
        )
        controller.tickOnlyForTest(now = 10_000L)
        controller.tickOnlyForTest(now = 15_000L)
        controller.tickOnlyForTest(now = 25_000L)
        controller.tickOnlyForTest(now = 30_000L)

        assertEquals(emptyList<Int>(), sound.bellStrikes)
        assertEquals(emptyList<Int>(), sound.clapperStrikes)
        assertEquals(listOf(1, 3, 1, 5), haptics.bellStrikes)
        assertEquals(listOf(2, 2), haptics.clapperStrikes)
        controller.end()
    }

    @Test
    fun oneMoreRound_fromFinished_silencesTailAndStartsRest() {
        val sound = RecordingSoundPlayer()
        val haptics = RecordingHaptics()
        val controller = TimerController(sound, haptics, clock = { 0L })
        controller.start(
            WorkoutConfig(
                roundSeconds = 15,
                warningSeconds = 0,
                countdownSeconds = 0,
                rounds = 1,
                breakSeconds = 20,
            ),
        )
        controller.tickOnlyForTest(now = 15_000L)

        controller.oneMoreRound()

        assertEquals(TimerPhase.BREAK, controller.state.value.phase)
        assertEquals(2, controller.state.value.totalRounds)
        assertEquals(20_000L, controller.state.value.remainingMillis)
        assertTrue(controller.state.value.isRunning)
        assertEquals(listOf(1, 5, 3), sound.bellStrikes)
        assertEquals(2, sound.silenceCount)
        assertEquals(2, haptics.cancelCount)
        controller.end()
    }

    /**
     * Advances the controller's internal timer without waiting for the
     * real-time ticker, mirroring how WorkoutTimer tests step the clock.
     */
    private fun TimerController.tickOnlyForTest(now: Long) {
        val timerField = TimerController::class.java.getDeclaredField("timer")
        timerField.isAccessible = true
        val timer = timerField.get(this) as WorkoutTimer
        timer.tick(now)
    }
}
