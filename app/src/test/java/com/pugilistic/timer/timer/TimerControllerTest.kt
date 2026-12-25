package com.pugilistic.timer.timer

import org.junit.Assert.assertEquals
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
        var clapperCount = 0
        var cancelCount = 0

        override fun playBell(strikes: Int) {
            bellStrikes += strikes
        }

        override fun playClapper() {
            clapperCount += 1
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
        assertEquals(0, haptics.clapperCount)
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
        assertEquals(1, haptics.clapperCount)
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
