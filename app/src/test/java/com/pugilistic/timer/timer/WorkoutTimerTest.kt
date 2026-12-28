package com.pugilistic.timer.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutTimerTest {

    private class CueRecorder : SoundCueSink {
        val cues = mutableListOf<SoundCue>()

        override fun emit(cue: SoundCue) {
            cues += cue
        }

        fun drain(): List<SoundCue> = cues.toList().also { cues.clear() }
    }

    private val bell1 = SoundCue.Bell(1)
    private val bell3 = SoundCue.Bell(3)
    private val bell5 = SoundCue.Bell(5)
    private val clapper2 = SoundCue.Clapper(2)
    private val silence = SoundCue.Silence

    private val standardConfig = WorkoutConfig(
        roundSeconds = 180,
        warningSeconds = 10,
        countdownSeconds = 10,
        rounds = 5,
        breakSeconds = 60,
    )

    @Test
    fun start_withCountdown_waitsBeforeFirstBell() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)

        timer.start(standardConfig, now = 0L)

        assertEquals(TimerPhase.COUNTDOWN, timer.snapshot.phase)
        assertEquals(0, timer.snapshot.round)
        assertEquals(10_000L, timer.snapshot.remainingMillis)
        assertEquals(10_000L, timer.snapshot.phaseDurationMillis)
        assertTrue(timer.snapshot.isActive)
        assertTrue(timer.snapshot.isRunning)
        assertTrue(recorder.cues.isEmpty())

        timer.tick(9_999L)
        assertEquals(TimerPhase.COUNTDOWN, timer.snapshot.phase)
        assertEquals(1L, timer.snapshot.remainingMillis)
        assertTrue(recorder.cues.isEmpty())

        timer.tick(10_000L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        assertEquals(180_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1), recorder.cues)

        // Repeated ticks at the same instant must not re-trigger the bell.
        timer.tick(10_000L)
        assertEquals(listOf(bell1), recorder.cues)
        assertEquals(180_000L, timer.snapshot.remainingMillis)
    }

    @Test
    fun warning_clapperFiresExactlyOnceAtThreshold() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = standardConfig.copy(countdownSeconds = 0)

        timer.start(config, now = 0L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(listOf(bell1), recorder.drain())

        timer.tick(169_999L)
        assertEquals(10_001L, timer.snapshot.remainingMillis)
        assertTrue(recorder.cues.isEmpty())

        timer.tick(170_000L)
        assertEquals(10_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(clapper2), recorder.drain())

        timer.tick(170_001L)
        timer.tick(175_000L)
        timer.tick(179_999L)
        assertEquals(1L, timer.snapshot.remainingMillis)
        assertTrue(recorder.cues.isEmpty())
    }

    @Test
    fun fullWorkout_producesExpectedCueSequence() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 30,
            warningSeconds = 10,
            countdownSeconds = 5,
            rounds = 2,
            breakSeconds = 20,
        )

        timer.start(config, now = 0L)
        assertEquals(TimerPhase.COUNTDOWN, timer.snapshot.phase)
        assertTrue(recorder.cues.isEmpty())

        timer.tick(5_000L) // countdown ends -> round 1 starts
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        assertEquals(listOf(bell1), recorder.drain())

        timer.tick(25_000L) // 10 seconds left in round 1 -> clapper
        assertEquals(listOf(clapper2), recorder.drain())

        timer.tick(35_000L) // round 1 ends -> triple bell, break starts
        assertEquals(TimerPhase.BREAK, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        assertEquals(20_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell3), recorder.drain())

        timer.tick(55_000L) // break ends -> round 2 starts
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(listOf(bell1), recorder.drain())

        timer.tick(75_000L) // warning in final round still claps once
        assertEquals(listOf(clapper2), recorder.drain())

        timer.tick(85_000L) // final round ends -> five bells, no triple bell
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(0L, timer.snapshot.remainingMillis)
        assertFalse(timer.snapshot.isActive)
        assertFalse(timer.snapshot.isPaused)
        assertEquals(listOf(bell5), recorder.drain())

        // Once finished, further ticks are inert.
        timer.tick(500_000L)
        assertTrue(recorder.cues.isEmpty())
    }

    @Test
    fun zeroCountdown_andZeroBreak_chainTransitionsImmediately() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 15,
            warningSeconds = 5,
            countdownSeconds = 0,
            rounds = 3,
            breakSeconds = 0,
        )

        timer.start(config, now = 0L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        assertEquals(15_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1), recorder.drain())

        timer.tick(15_000L) // triple bell + immediate next-round bell
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(15_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell3, bell1), recorder.drain())

        timer.tick(30_000L)
        assertEquals(3, timer.snapshot.round)
        assertEquals(listOf(bell3, bell1), recorder.drain())

        timer.tick(40_000L)
        assertEquals(listOf(clapper2), recorder.drain())

        timer.tick(45_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(listOf(bell5), recorder.drain())
    }

    @Test
    fun tick_carriesOvershootIntoNewPhase() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 30,
            warningSeconds = 10,
            countdownSeconds = 10,
            rounds = 2,
            breakSeconds = 20,
        )

        timer.start(config, now = 0L)
        timer.tick(12_500L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        assertEquals(27_500L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1), recorder.drain())

        // Round 1 ended at 40_000; break started exactly then, leaving 19s at 41_000.
        timer.tick(41_000L)
        assertEquals(TimerPhase.BREAK, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        assertEquals(19_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell3), recorder.drain())

        // Break ended at 60_000; round 2 started then, leaving 29s at 61_000.
        timer.tick(61_000L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(29_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1), recorder.drain())

        // Round 2 ended at 90_000; the jump lands directly on the finish.
        timer.tick(95_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(listOf(bell5), recorder.drain())
    }

    @Test
    fun singleLongTick_canFinishEntireWorkout() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 15,
            warningSeconds = 5,
            countdownSeconds = 5,
            rounds = 3,
            breakSeconds = 10,
        )

        timer.start(config, now = 0L)
        timer.tick(1_000_000L)

        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(3, timer.snapshot.round)
        assertEquals(0L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1, bell3, bell1, bell3, bell1, bell5), recorder.cues)
    }

    @Test
    fun warning_isSkippedWhenTickJumpsStraightToRoundEnd() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = standardConfig.copy(countdownSeconds = 0, rounds = 1, roundSeconds = 30)

        timer.start(config, now = 0L)
        recorder.drain()

        // No tick happened while inside the warning window, so the clapper is
        // skipped rather than fired on top of the closing bell.
        timer.tick(30_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(listOf(bell5), recorder.drain())
    }

    @Test
    fun pause_freezesTimeAndResumeContinuesFromSamePoint() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 30,
            warningSeconds = 10,
            countdownSeconds = 0,
            rounds = 2,
            breakSeconds = 20,
        )

        timer.start(config, now = 0L)
        timer.tick(10_000L)
        assertEquals(20_000L, timer.snapshot.remainingMillis)
        recorder.drain()

        timer.pause(12_000L)
        assertTrue(timer.snapshot.isPaused)
        assertTrue(timer.snapshot.isActive)
        assertFalse(timer.snapshot.isRunning)
        assertEquals(18_000L, timer.snapshot.remainingMillis)

        timer.tick(100_000L)
        assertEquals(18_000L, timer.snapshot.remainingMillis)
        assertTrue(timer.snapshot.isPaused)
        assertTrue(recorder.cues.isEmpty())

        timer.pause(101_000L) // double pause is a no-op
        assertEquals(18_000L, timer.snapshot.remainingMillis)

        timer.resume(200_000L) // round now ends at 218_000
        assertFalse(timer.snapshot.isPaused)
        assertEquals(18_000L, timer.snapshot.remainingMillis)

        timer.tick(205_000L)
        assertEquals(13_000L, timer.snapshot.remainingMillis)
        assertTrue(recorder.cues.isEmpty())

        timer.tick(208_000L)
        assertEquals(10_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(clapper2), recorder.drain())

        timer.tick(210_000L)
        assertEquals(8_000L, timer.snapshot.remainingMillis)

        timer.tick(218_000L) // round ends -> triple bell, break begins
        assertEquals(TimerPhase.BREAK, timer.snapshot.phase)
        assertEquals(20_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell3), recorder.drain())

        // Pausing inside the break works the same way.
        timer.tick(220_000L)
        timer.pause(220_000L)
        assertEquals(18_000L, timer.snapshot.remainingMillis)
        timer.resume(230_000L) // break now ends at 248_000

        timer.tick(248_000L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(listOf(bell1), recorder.drain())
    }

    @Test
    fun pauseAtPhaseBoundary_catchesUpThenPausesInNewPhase() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 30,
            warningSeconds = 10,
            countdownSeconds = 10,
            rounds = 2,
            breakSeconds = 20,
        )

        timer.start(config, now = 0L)
        timer.pause(10_000L)

        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        assertTrue(timer.snapshot.isPaused)
        assertEquals(30_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1), recorder.drain())

        timer.tick(50_000L)
        assertEquals(30_000L, timer.snapshot.remainingMillis)

        timer.resume(50_000L) // round ends at 80_000
        timer.tick(70_000L)
        assertEquals(10_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(clapper2), recorder.drain())
    }

    @Test
    fun pauseAndResume_areNoOpsAfterFinish() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 15,
            warningSeconds = 5,
            countdownSeconds = 0,
            rounds = 1,
            breakSeconds = 0,
        )

        timer.start(config, now = 0L)
        timer.tick(15_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        recorder.drain()

        timer.pause(16_000L)
        timer.resume(17_000L)
        timer.tick(18_000L)

        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertFalse(timer.snapshot.isPaused)
        assertEquals(0L, timer.snapshot.remainingMillis)
        assertTrue(recorder.cues.isEmpty())
    }

    @Test
    fun reset_stopsActiveWorkoutAndSilencesPendingCues() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)

        timer.start(standardConfig, now = 0L)
        timer.tick(5_000L)
        recorder.drain()

        timer.reset()

        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
        assertEquals(0, timer.snapshot.round)
        assertFalse(timer.snapshot.isActive)
        assertFalse(timer.snapshot.isPaused)
        assertEquals(180_000L, timer.snapshot.remainingMillis)
        assertEquals(180_000L, timer.snapshot.phaseDurationMillis)
        assertEquals(listOf(silence), recorder.drain())

        timer.tick(500_000L)
        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
        assertTrue(recorder.cues.isEmpty())
    }

    @Test
    fun reset_canInstallANewIdleConfig() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val replacement = standardConfig.copy(roundSeconds = 300, rounds = 3)
        timer.updateIdleConfig(replacement)

        timer.reset(replacement)

        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
        assertEquals(300_000L, timer.snapshot.remainingMillis)
        assertEquals(3, timer.snapshot.totalRounds)
        assertTrue(recorder.cues.isEmpty())
    }

    @Test
    fun resetFromFinished_emitsSilenceToCutOffTailBells() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 15,
            warningSeconds = 5,
            countdownSeconds = 0,
            rounds = 1,
            breakSeconds = 0,
        )

        timer.start(config, now = 0L)
        timer.tick(15_000L)
        recorder.drain()

        timer.reset()

        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
        assertEquals(listOf(silence), recorder.cues)
    }

    @Test
    fun startFromFinished_beginsANewWorkout() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val first = WorkoutConfig(
            roundSeconds = 15,
            warningSeconds = 5,
            countdownSeconds = 0,
            rounds = 1,
            breakSeconds = 0,
        )
        timer.start(first, now = 0L)
        timer.tick(15_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        recorder.drain()

        val second = standardConfig.copy(countdownSeconds = 5, rounds = 2)
        timer.start(second, now = 100_000L)

        assertEquals(TimerPhase.COUNTDOWN, timer.snapshot.phase)
        assertEquals(5_000L, timer.snapshot.remainingMillis)
        assertEquals(second, timer.snapshot.config)
        assertEquals(2, timer.snapshot.totalRounds)
        assertTrue(recorder.cues.isEmpty())
    }

    @Test
    fun startWhileActive_isIgnored() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)

        timer.start(standardConfig, now = 0L)
        timer.tick(3_000L)
        recorder.drain()

        val different = standardConfig.copy(roundSeconds = 300, rounds = 12)
        timer.start(different, now = 3_500L)

        assertEquals(TimerPhase.COUNTDOWN, timer.snapshot.phase)
        assertEquals(7_000L, timer.snapshot.remainingMillis)
        assertEquals(standardConfig, timer.snapshot.config)
        assertTrue(recorder.cues.isEmpty())
    }

    @Test
    fun warningDisabled_whenZero_noClapper() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 20,
            warningSeconds = 0,
            countdownSeconds = 0,
            rounds = 1,
            breakSeconds = 0,
        )

        timer.start(config, now = 0L)
        timer.tick(10_000L)
        timer.tick(20_000L)

        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(listOf(bell1, bell5), recorder.cues)
    }

    @Test
    fun updateIdleConfig_onlyAffectsIdleState() {
        val timer = WorkoutTimer(standardConfig)
        val threeMinuteFiveRound = standardConfig.copy(roundSeconds = 300, rounds = 3, breakSeconds = 30)

        timer.updateIdleConfig(threeMinuteFiveRound)
        assertEquals(TimerPhase.IDLE, timer.snapshot.phase)
        assertEquals(300_000L, timer.snapshot.remainingMillis)
        assertEquals(3, timer.snapshot.totalRounds)
        assertEquals(30_000L, timer.snapshot.config.breakSeconds * 1000L)

        timer.start(threeMinuteFiveRound, now = 0L)
        timer.updateIdleConfig(standardConfig)
        assertEquals(threeMinuteFiveRound, timer.snapshot.config)
        assertEquals(TimerPhase.COUNTDOWN, timer.snapshot.phase)
    }

    @Test
    fun remainingFraction_tracksRemainingTime() {
        val timer = WorkoutTimer()
        val config = standardConfig.copy(roundSeconds = 100, warningSeconds = 10, countdownSeconds = 0, rounds = 1)

        timer.start(config, now = 0L)
        assertEquals(1f, timer.snapshot.remainingFraction, 0f)

        timer.tick(25_000L)
        assertEquals(0.75f, timer.snapshot.remainingFraction, 0.0001f)

        timer.tick(100_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(0f, timer.snapshot.remainingFraction, 0f)
    }

    @Test
    fun sanitized_clampsOutOfRangeValues() {
        val tooSmall = WorkoutConfig(
            roundSeconds = 1,
            warningSeconds = 500,
            countdownSeconds = 500,
            rounds = 0,
            breakSeconds = 5_000,
        ).sanitized()

        assertEquals(
            WorkoutConfig(
                roundSeconds = 15,
                warningSeconds = 10,
                countdownSeconds = 500,
                rounds = 1,
                breakSeconds = 5_000,
            ),
            tooSmall,
        )

        val tooLarge = WorkoutConfig(
            roundSeconds = 10_000,
            warningSeconds = -5,
            countdownSeconds = -1,
            rounds = 100,
            breakSeconds = -10,
        ).sanitized()

        assertEquals(
            WorkoutConfig(
                roundSeconds = 10_000,
                warningSeconds = 0,
                countdownSeconds = 0,
                rounds = 100,
                breakSeconds = 0,
            ),
            tooLarge,
        )

        // Warning always keeps a 5-second gap before the closing bell.
        assertEquals(175, WorkoutConfig(roundSeconds = 180, warningSeconds = 180).sanitized().warningSeconds)

        // Spec defaults are already valid.
        assertEquals(WorkoutConfig(), WorkoutConfig().sanitized())
        assertEquals(180, WorkoutConfig.DEFAULT_ROUND_SECONDS)
        assertEquals(10, WorkoutConfig.DEFAULT_WARNING_SECONDS)
        assertEquals(10, WorkoutConfig.DEFAULT_COUNTDOWN_SECONDS)
        assertEquals(5, WorkoutConfig.DEFAULT_ROUNDS)
        assertEquals(60, WorkoutConfig.DEFAULT_BREAK_SECONDS)
    }

    @Test
    fun skipRest_jumpsStraightToNextRoundWithoutBreak() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 30,
            warningSeconds = 10,
            countdownSeconds = 0,
            rounds = 3,
            breakSeconds = 60,
            skipRest = true,
        )

        timer.start(config, now = 0L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        recorder.drain()

        timer.tick(30_000L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(listOf(bell3, bell1), recorder.drain())
    }

    @Test
    fun skipRestNow_endsBreakEarlyAndStartsNextRound() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = standardConfig.copy(countdownSeconds = 0, breakSeconds = 60)

        timer.start(config, now = 0L)
        timer.tick(180_000L)
        assertEquals(TimerPhase.BREAK, timer.snapshot.phase)
        recorder.drain()

        timer.skipRest(now = 190_000L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(180_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1), recorder.drain())
    }

    @Test
    fun noMaxRounds_allowsLargeRoundCounts() {
        val config = WorkoutConfig(rounds = 250).sanitized()
        assertEquals(250, config.rounds)
    }

    @Test
    fun startNow_endsCountdownEarlyAndStartsRoundOne() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = standardConfig.copy(countdownSeconds = 30, rounds = 2)

        timer.start(config, now = 0L)
        assertEquals(TimerPhase.COUNTDOWN, timer.snapshot.phase)
        recorder.drain()

        timer.startNow(now = 5_000L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(1, timer.snapshot.round)
        assertEquals(180_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1), recorder.drain())
    }

    @Test
    fun durations_allowUpTo99Hours59Minutes59Seconds() {
        val max = WorkoutConfig.MAX_DURATION_SECONDS
        assertEquals(99 * 3600 + 59 * 60 + 59, max)
        val config = WorkoutConfig(
            roundSeconds = max,
            warningSeconds = WorkoutConfig.MAX_WARNING_SECONDS,
            countdownSeconds = max,
            breakSeconds = max,
        ).sanitized()
        assertEquals(max, config.roundSeconds)
        assertEquals(WorkoutConfig.MAX_WARNING_SECONDS, config.warningSeconds)
        assertEquals(max, config.countdownSeconds)
        assertEquals(max, config.breakSeconds)
    }

    @Test
    fun intervalWarning_firesEveryNSecondsDuringRound() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 30,
            warningSeconds = 10,
            warningMode = WarningMode.INTERVAL,
            countdownSeconds = 0,
            rounds = 1,
            breakSeconds = 0,
        )

        timer.start(config, now = 0L)
        assertEquals(listOf(bell1), recorder.drain())

        timer.tick(9_999L)
        assertTrue(recorder.cues.isEmpty())

        timer.tick(10_000L)
        assertEquals(listOf(clapper2), recorder.drain())

        timer.tick(15_000L)
        timer.tick(19_999L)
        assertTrue(recorder.cues.isEmpty())

        timer.tick(20_000L)
        assertEquals(listOf(clapper2), recorder.drain())

        // The final boundary is the closing bell, not a third clapper.
        timer.tick(30_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(listOf(bell5), recorder.drain())
    }

    @Test
    fun intervalWarning_resetsForEachRoundAndCanBeDisabled() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 20,
            warningSeconds = 5,
            warningMode = WarningMode.INTERVAL,
            countdownSeconds = 0,
            rounds = 2,
            breakSeconds = 10,
        )

        timer.start(config, now = 0L)
        recorder.drain()

        timer.tick(5_000L)
        timer.tick(10_000L)
        timer.tick(15_000L)
        assertEquals(listOf(clapper2, clapper2, clapper2), recorder.drain())

        timer.tick(20_000L) // rest starts
        timer.tick(30_000L) // round 2 starts
        assertEquals(listOf(bell3, bell1), recorder.drain())

        timer.tick(35_000L)
        assertEquals(listOf(clapper2), recorder.drain())

        val disabledRecorder = CueRecorder()
        val disabledTimer = WorkoutTimer(onCue = disabledRecorder)
        disabledTimer.start(
            config.copy(warningSeconds = 0, rounds = 1),
            now = 0L,
        )
        disabledRecorder.drain()
        disabledTimer.tick(5_000L)
        disabledTimer.tick(10_000L)
        assertTrue(disabledRecorder.cues.isEmpty())
    }

    @Test
    fun warningMode_storageKeysRoundTrip() {
        WarningMode.entries.forEach { mode ->
            assertEquals(mode, WarningMode.fromStorage(mode.storageKey))
        }
        assertEquals(WarningMode.END_OF_ROUND, WarningMode.fromStorage(null))
        assertEquals(WarningMode.END_OF_ROUND, WarningMode.fromStorage("unknown"))
        assertEquals(listOf("end_of_round", "interval"), WarningMode.entries.map { it.storageKey })
    }

    @Test
    fun oneMoreRound_fromFinished_restsThenRunsOneExtraRound() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 30,
            warningSeconds = 10,
            countdownSeconds = 0,
            rounds = 2,
            breakSeconds = 20,
        )

        timer.start(config, now = 0L)
        recorder.drain()
        timer.tick(30_000L) // round 1 ends
        recorder.drain()
        timer.tick(50_000L) // rest ends, round 2 starts
        recorder.drain()
        timer.tick(80_000L) // round 2 ends
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(listOf(bell5), recorder.drain())

        timer.oneMoreRound(now = 100_000L)
        assertEquals(TimerPhase.BREAK, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(3, timer.snapshot.totalRounds)
        assertEquals(20_000L, timer.snapshot.remainingMillis)
        assertEquals(20_000L, timer.snapshot.phaseDurationMillis)
        assertTrue(timer.snapshot.isRunning)
        assertEquals(listOf(bell3), recorder.drain())

        timer.tick(120_000L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(3, timer.snapshot.round)
        assertEquals(3, timer.snapshot.totalRounds)
        assertEquals(30_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell1), recorder.drain())

        timer.tick(150_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        assertEquals(3, timer.snapshot.round)
        assertEquals(listOf(bell5), recorder.drain())
    }

    @Test
    fun oneMoreRound_withoutRest_startsExtraRoundImmediately() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        val config = WorkoutConfig(
            roundSeconds = 15,
            warningSeconds = 5,
            countdownSeconds = 0,
            rounds = 1,
            breakSeconds = 0,
        )

        timer.start(config, now = 0L)
        timer.tick(15_000L)
        assertEquals(TimerPhase.FINISHED, timer.snapshot.phase)
        recorder.drain()

        timer.oneMoreRound(now = 20_000L)
        assertEquals(TimerPhase.ROUND, timer.snapshot.phase)
        assertEquals(2, timer.snapshot.round)
        assertEquals(2, timer.snapshot.totalRounds)
        assertEquals(15_000L, timer.snapshot.remainingMillis)
        assertEquals(listOf(bell3, bell1), recorder.drain())
    }

    @Test
    fun oneMoreRound_isIgnoredUnlessFinished() {
        val recorder = CueRecorder()
        val timer = WorkoutTimer(onCue = recorder)
        timer.start(standardConfig, now = 0L)
        recorder.drain()

        timer.oneMoreRound(now = 5_000L)

        assertEquals(TimerPhase.COUNTDOWN, timer.snapshot.phase)
        assertEquals(5, timer.snapshot.totalRounds)
        assertTrue(recorder.cues.isEmpty())
    }
}
