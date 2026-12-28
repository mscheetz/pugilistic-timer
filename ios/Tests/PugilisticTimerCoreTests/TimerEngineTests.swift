import XCTest
@testable import PugilisticTimerCore

final class TimerEngineTests: XCTestCase {

    private final class CueRecorder {
        var cues: [SoundCue] = []

        func drain() -> [SoundCue] {
            let current = cues
            cues.removeAll()
            return current
        }
    }

    private let bell1 = SoundCue.bell(strikes: 1)
    private let bell3 = SoundCue.bell(strikes: 3)
    private let bell5 = SoundCue.bell(strikes: 5)
    private let clapper2 = SoundCue.clapper(strikes: 2)
    private let silence = SoundCue.silence

    private let standardConfig = WorkoutConfig(
        roundSeconds: 180,
        warningSeconds: 10,
        countdownSeconds: 10,
        rounds: 5,
        breakSeconds: 60
    )

    private func makeTimer(_ recorder: CueRecorder) -> WorkoutTimer {
        WorkoutTimer(onCue: { recorder.cues.append($0) })
    }

    func testStartWithCountdownWaitsBeforeFirstBell() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)

        timer.start(config: standardConfig, now: 0)

        XCTAssertEqual(timer.snapshot.phase, .countdown)
        XCTAssertEqual(timer.snapshot.round, 0)
        XCTAssertEqual(timer.snapshot.remainingMillis, 10_000)
        XCTAssertEqual(timer.snapshot.phaseDurationMillis, 10_000)
        XCTAssertTrue(timer.snapshot.isActive)
        XCTAssertTrue(timer.snapshot.isRunning)
        XCTAssertTrue(recorder.cues.isEmpty)

        timer.tick(now: 9_999)
        XCTAssertEqual(timer.snapshot.phase, .countdown)
        XCTAssertEqual(timer.snapshot.remainingMillis, 1)
        XCTAssertTrue(recorder.cues.isEmpty)

        timer.tick(now: 10_000)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 1)
        XCTAssertEqual(timer.snapshot.remainingMillis, 180_000)
        XCTAssertEqual(recorder.cues, [bell1])

        // Repeated ticks at the same instant must not re-trigger the bell.
        timer.tick(now: 10_000)
        XCTAssertEqual(recorder.cues, [bell1])
        XCTAssertEqual(timer.snapshot.remainingMillis, 180_000)
    }

    func testWarningClapperFiresExactlyOnceAtThreshold() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 180,
            warningSeconds: 10,
            countdownSeconds: 0,
            rounds: 5,
            breakSeconds: 60
        )

        timer.start(config: config, now: 0)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(recorder.drain(), [bell1])

        timer.tick(now: 169_999)
        XCTAssertEqual(timer.snapshot.remainingMillis, 10_001)
        XCTAssertTrue(recorder.cues.isEmpty)

        timer.tick(now: 170_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 10_000)
        XCTAssertEqual(recorder.drain(), [clapper2])

        timer.tick(now: 170_001)
        timer.tick(now: 175_000)
        timer.tick(now: 179_999)
        XCTAssertEqual(timer.snapshot.remainingMillis, 1)
        XCTAssertTrue(recorder.cues.isEmpty)
    }

    func testFullWorkoutProducesExpectedCueSequence() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 30,
            warningSeconds: 10,
            countdownSeconds: 5,
            rounds: 2,
            breakSeconds: 20
        )

        timer.start(config: config, now: 0)
        XCTAssertEqual(timer.snapshot.phase, .countdown)
        XCTAssertTrue(recorder.cues.isEmpty)

        timer.tick(now: 5_000) // countdown ends -> round 1 starts
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 1)
        XCTAssertEqual(recorder.drain(), [bell1])

        timer.tick(now: 25_000) // 10 seconds left in round 1 -> clapper
        XCTAssertEqual(recorder.drain(), [clapper2])

        timer.tick(now: 35_000) // round 1 ends -> triple bell, break starts
        XCTAssertEqual(timer.snapshot.phase, .rest)
        XCTAssertEqual(timer.snapshot.round, 1)
        XCTAssertEqual(timer.snapshot.remainingMillis, 20_000)
        XCTAssertEqual(recorder.drain(), [bell3])

        timer.tick(now: 55_000) // break ends -> round 2 starts
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(recorder.drain(), [bell1])

        timer.tick(now: 75_000) // warning in final round still claps once
        XCTAssertEqual(recorder.drain(), [clapper2])

        timer.tick(now: 85_000) // final round ends -> five bells, no triple bell
        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(timer.snapshot.remainingMillis, 0)
        XCTAssertFalse(timer.snapshot.isActive)
        XCTAssertFalse(timer.snapshot.isPaused)
        XCTAssertEqual(recorder.drain(), [bell5])

        // Once finished, further ticks are inert.
        timer.tick(now: 500_000)
        XCTAssertTrue(recorder.cues.isEmpty)
    }

    func testZeroCountdownAndZeroBreakChainTransitionsImmediately() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 15,
            warningSeconds: 5,
            countdownSeconds: 0,
            rounds: 3,
            breakSeconds: 0
        )

        timer.start(config: config, now: 0)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 1)
        XCTAssertEqual(timer.snapshot.remainingMillis, 15_000)
        XCTAssertEqual(recorder.drain(), [bell1])

        timer.tick(now: 15_000) // triple bell + immediate next-round bell
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(timer.snapshot.remainingMillis, 15_000)
        XCTAssertEqual(recorder.drain(), [bell3, bell1])

        timer.tick(now: 30_000)
        XCTAssertEqual(timer.snapshot.round, 3)
        XCTAssertEqual(recorder.drain(), [bell3, bell1])

        timer.tick(now: 40_000)
        XCTAssertEqual(recorder.drain(), [clapper2])

        timer.tick(now: 45_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(recorder.drain(), [bell5])
    }

    func testTickCarriesOvershootIntoNewPhase() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 30,
            warningSeconds: 10,
            countdownSeconds: 10,
            rounds: 2,
            breakSeconds: 20
        )

        timer.start(config: config, now: 0)
        timer.tick(now: 12_500)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 1)
        XCTAssertEqual(timer.snapshot.remainingMillis, 27_500)
        XCTAssertEqual(recorder.drain(), [bell1])

        // Round 1 ended at 40_000; break started then, leaving 19s at 41_000.
        timer.tick(now: 41_000)
        XCTAssertEqual(timer.snapshot.phase, .rest)
        XCTAssertEqual(timer.snapshot.round, 1)
        XCTAssertEqual(timer.snapshot.remainingMillis, 19_000)
        XCTAssertEqual(recorder.drain(), [bell3])

        // Break ended at 60_000; round 2 started then, leaving 29s at 61_000.
        timer.tick(now: 61_000)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(timer.snapshot.remainingMillis, 29_000)
        XCTAssertEqual(recorder.drain(), [bell1])

        // Round 2 ended at 90_000; the jump lands directly on the finish.
        timer.tick(now: 95_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(recorder.drain(), [bell5])
    }

    func testSingleLongTickCanFinishEntireWorkout() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 15,
            warningSeconds: 5,
            countdownSeconds: 5,
            rounds: 3,
            breakSeconds: 10
        )

        timer.start(config: config, now: 0)
        timer.tick(now: 1_000_000)

        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(timer.snapshot.round, 3)
        XCTAssertEqual(timer.snapshot.remainingMillis, 0)
        XCTAssertEqual(recorder.cues, [bell1, bell3, bell1, bell3, bell1, bell5])
    }

    func testWarningIsSkippedWhenTickJumpsStraightToRoundEnd() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 30,
            warningSeconds: 10,
            countdownSeconds: 0,
            rounds: 1,
            breakSeconds: 60
        )

        timer.start(config: config, now: 0)
        _ = recorder.drain()

        // No tick happened while inside the warning window, so the clapper is
        // skipped rather than fired on top of the closing bell.
        timer.tick(now: 30_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(recorder.drain(), [bell5])
    }

    func testPauseFreezesTimeAndResumeContinuesFromSamePoint() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 30,
            warningSeconds: 10,
            countdownSeconds: 0,
            rounds: 2,
            breakSeconds: 20
        )

        timer.start(config: config, now: 0)
        timer.tick(now: 10_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 20_000)
        _ = recorder.drain()

        timer.pause(now: 12_000)
        XCTAssertTrue(timer.snapshot.isPaused)
        XCTAssertTrue(timer.snapshot.isActive)
        XCTAssertFalse(timer.snapshot.isRunning)
        XCTAssertEqual(timer.snapshot.remainingMillis, 18_000)

        timer.tick(now: 100_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 18_000)
        XCTAssertTrue(timer.snapshot.isPaused)
        XCTAssertTrue(recorder.cues.isEmpty)

        timer.pause(now: 101_000) // double pause is a no-op
        XCTAssertEqual(timer.snapshot.remainingMillis, 18_000)

        timer.resume(now: 200_000) // round now ends at 218_000
        XCTAssertFalse(timer.snapshot.isPaused)
        XCTAssertEqual(timer.snapshot.remainingMillis, 18_000)

        timer.tick(now: 205_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 13_000)
        XCTAssertTrue(recorder.cues.isEmpty)

        timer.tick(now: 208_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 10_000)
        XCTAssertEqual(recorder.drain(), [clapper2])

        timer.tick(now: 210_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 8_000)

        timer.tick(now: 218_000) // round ends -> triple bell, break begins
        XCTAssertEqual(timer.snapshot.phase, .rest)
        XCTAssertEqual(timer.snapshot.remainingMillis, 20_000)
        XCTAssertEqual(recorder.drain(), [bell3])

        // Pausing inside the break works the same way.
        timer.tick(now: 220_000)
        timer.pause(now: 220_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 18_000)
        timer.resume(now: 230_000) // break now ends at 248_000

        timer.tick(now: 248_000)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(recorder.drain(), [bell1])
    }

    func testPauseAtPhaseBoundaryCatchesUpThenPausesInNewPhase() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 30,
            warningSeconds: 10,
            countdownSeconds: 10,
            rounds: 2,
            breakSeconds: 20
        )

        timer.start(config: config, now: 0)
        timer.pause(now: 10_000)

        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 1)
        XCTAssertTrue(timer.snapshot.isPaused)
        XCTAssertEqual(timer.snapshot.remainingMillis, 30_000)
        XCTAssertEqual(recorder.drain(), [bell1])

        timer.tick(now: 50_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 30_000)

        timer.resume(now: 50_000) // round ends at 80_000
        timer.tick(now: 70_000)
        XCTAssertEqual(timer.snapshot.remainingMillis, 10_000)
        XCTAssertEqual(recorder.drain(), [clapper2])
    }

    func testPauseAndResumeAreNoOpsAfterFinish() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 15,
            warningSeconds: 5,
            countdownSeconds: 0,
            rounds: 1,
            breakSeconds: 0
        )

        timer.start(config: config, now: 0)
        timer.tick(now: 15_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        _ = recorder.drain()

        timer.pause(now: 16_000)
        timer.resume(now: 17_000)
        timer.tick(now: 18_000)

        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertFalse(timer.snapshot.isPaused)
        XCTAssertEqual(timer.snapshot.remainingMillis, 0)
        XCTAssertTrue(recorder.cues.isEmpty)
    }

    func testResetStopsActiveWorkoutAndSilencesPendingCues() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)

        timer.start(config: standardConfig, now: 0)
        timer.tick(now: 5_000)
        _ = recorder.drain()

        timer.reset()

        XCTAssertEqual(timer.snapshot.phase, .idle)
        XCTAssertEqual(timer.snapshot.round, 0)
        XCTAssertFalse(timer.snapshot.isActive)
        XCTAssertFalse(timer.snapshot.isPaused)
        XCTAssertEqual(timer.snapshot.remainingMillis, 180_000)
        XCTAssertEqual(timer.snapshot.phaseDurationMillis, 180_000)
        XCTAssertEqual(recorder.drain(), [silence])

        timer.tick(now: 500_000)
        XCTAssertEqual(timer.snapshot.phase, .idle)
        XCTAssertTrue(recorder.cues.isEmpty)
    }

    func testResetCanInstallANewIdleConfig() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let replacement = WorkoutConfig(
            roundSeconds: 300,
            warningSeconds: 10,
            countdownSeconds: 10,
            rounds: 3,
            breakSeconds: 60
        )
        timer.updateIdleConfig(replacement)

        timer.reset(config: replacement)

        XCTAssertEqual(timer.snapshot.phase, .idle)
        XCTAssertEqual(timer.snapshot.remainingMillis, 300_000)
        XCTAssertEqual(timer.snapshot.totalRounds, 3)
        XCTAssertTrue(recorder.cues.isEmpty)
    }

    func testResetFromFinishedEmitsSilenceToCutOffTailBells() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 15,
            warningSeconds: 5,
            countdownSeconds: 0,
            rounds: 1,
            breakSeconds: 0
        )

        timer.start(config: config, now: 0)
        timer.tick(now: 15_000)
        _ = recorder.drain()

        timer.reset()

        XCTAssertEqual(timer.snapshot.phase, .idle)
        XCTAssertEqual(recorder.cues, [silence])
    }

    func testStartFromFinishedBeginsANewWorkout() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let first = WorkoutConfig(
            roundSeconds: 15,
            warningSeconds: 5,
            countdownSeconds: 0,
            rounds: 1,
            breakSeconds: 0
        )
        timer.start(config: first, now: 0)
        timer.tick(now: 15_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        _ = recorder.drain()

        let second = WorkoutConfig(
            roundSeconds: 180,
            warningSeconds: 10,
            countdownSeconds: 5,
            rounds: 2,
            breakSeconds: 60
        )
        timer.start(config: second, now: 100_000)

        XCTAssertEqual(timer.snapshot.phase, .countdown)
        XCTAssertEqual(timer.snapshot.remainingMillis, 5_000)
        XCTAssertEqual(timer.snapshot.config, second)
        XCTAssertEqual(timer.snapshot.totalRounds, 2)
        XCTAssertTrue(recorder.cues.isEmpty)
    }

    func testStartWhileActiveIsIgnored() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)

        timer.start(config: standardConfig, now: 0)
        timer.tick(now: 3_000)
        _ = recorder.drain()

        let different = WorkoutConfig(
            roundSeconds: 300,
            warningSeconds: 10,
            countdownSeconds: 10,
            rounds: 12,
            breakSeconds: 60
        )
        timer.start(config: different, now: 3_500)

        XCTAssertEqual(timer.snapshot.phase, .countdown)
        XCTAssertEqual(timer.snapshot.remainingMillis, 7_000)
        XCTAssertEqual(timer.snapshot.config, standardConfig)
        XCTAssertTrue(recorder.cues.isEmpty)
    }

    func testWarningDisabledWhenZeroNoClapper() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 20,
            warningSeconds: 0,
            countdownSeconds: 0,
            rounds: 1,
            breakSeconds: 0
        )

        timer.start(config: config, now: 0)
        timer.tick(now: 10_000)
        timer.tick(now: 20_000)

        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(recorder.cues, [bell1, bell5])
    }

    func testUpdateIdleConfigOnlyAffectsIdleState() {
        let timer = WorkoutTimer(initialConfig: standardConfig)
        let threeMinuteFiveRound = WorkoutConfig(
            roundSeconds: 300,
            warningSeconds: 10,
            countdownSeconds: 10,
            rounds: 3,
            breakSeconds: 30
        )

        timer.updateIdleConfig(threeMinuteFiveRound)
        XCTAssertEqual(timer.snapshot.phase, .idle)
        XCTAssertEqual(timer.snapshot.remainingMillis, 300_000)
        XCTAssertEqual(timer.snapshot.totalRounds, 3)
        XCTAssertEqual(timer.snapshot.config.breakSeconds, 30)

        timer.start(config: threeMinuteFiveRound, now: 0)
        timer.updateIdleConfig(standardConfig)
        XCTAssertEqual(timer.snapshot.config, threeMinuteFiveRound)
        XCTAssertEqual(timer.snapshot.phase, .countdown)
    }

    func testRemainingFractionTracksRemainingTime() {
        let timer = WorkoutTimer()
        let config = WorkoutConfig(
            roundSeconds: 100,
            warningSeconds: 10,
            countdownSeconds: 0,
            rounds: 1,
            breakSeconds: 60
        )

        timer.start(config: config, now: 0)
        XCTAssertEqual(timer.snapshot.remainingFraction, 1.0, accuracy: 0.0001)

        timer.tick(now: 25_000)
        XCTAssertEqual(timer.snapshot.remainingFraction, 0.75, accuracy: 0.0001)

        timer.tick(now: 100_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(timer.snapshot.remainingFraction, 0, accuracy: 0.0001)
    }

    func testSanitizedClampsOutOfRangeValues() {
        let tooSmall = WorkoutConfig(
            roundSeconds: 1,
            warningSeconds: 500,
            countdownSeconds: 500,
            rounds: 0,
            breakSeconds: 5_000
        ).sanitized()

        XCTAssertEqual(
            tooSmall,
            WorkoutConfig(
                roundSeconds: 15,
                warningSeconds: 10,
                countdownSeconds: 500,
                rounds: 1,
                breakSeconds: 5_000
            )
        )

        let tooLarge = WorkoutConfig(
            roundSeconds: 10_000,
            warningSeconds: -5,
            countdownSeconds: -1,
            rounds: 100,
            breakSeconds: -10
        ).sanitized()

        XCTAssertEqual(
            tooLarge,
            WorkoutConfig(
                roundSeconds: 10_000,
                warningSeconds: 0,
                countdownSeconds: 0,
                rounds: 100,
                breakSeconds: 0
            )
        )

        // Warning always keeps a 5-second gap before the closing bell.
        XCTAssertEqual(
            WorkoutConfig(roundSeconds: 180, warningSeconds: 180).sanitized().warningSeconds,
            175
        )

        // Spec defaults are already valid.
        XCTAssertEqual(WorkoutConfig().sanitized(), WorkoutConfig())
        XCTAssertEqual(WorkoutConfig.defaultRoundSeconds, 180)
        XCTAssertEqual(WorkoutConfig.defaultWarningSeconds, 10)
        XCTAssertEqual(WorkoutConfig.defaultCountdownSeconds, 10)
        XCTAssertEqual(WorkoutConfig.defaultRounds, 5)
        XCTAssertEqual(WorkoutConfig.defaultBreakSeconds, 60)
    }

    func testSkipRestJumpsStraightToNextRoundWithoutBreak() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 30,
            warningSeconds: 10,
            countdownSeconds: 0,
            rounds: 3,
            breakSeconds: 60,
            skipRest: true
        )

        timer.start(config: config, now: 0)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 1)
        _ = recorder.drain()

        timer.tick(now: 30_000)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(recorder.drain(), [bell3, bell1])
    }

    func testSkipRestNowEndsBreakEarlyAndStartsNextRound() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 180,
            warningSeconds: 10,
            countdownSeconds: 0,
            rounds: 5,
            breakSeconds: 60
        )

        timer.start(config: config, now: 0)
        timer.tick(now: 180_000)
        XCTAssertEqual(timer.snapshot.phase, .rest)
        _ = recorder.drain()

        timer.skipRest(now: 190_000)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(timer.snapshot.remainingMillis, 180_000)
        XCTAssertEqual(recorder.drain(), [bell1])
    }

    func testNoMaxRoundsAllowsLargeRoundCounts() {
        XCTAssertEqual(WorkoutConfig(rounds: 250).sanitized().rounds, 250)
    }

    func testStartNowEndsCountdownEarlyAndStartsRoundOne() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 180,
            warningSeconds: 10,
            countdownSeconds: 30,
            rounds: 2,
            breakSeconds: 60
        )

        timer.start(config: config, now: 0)
        XCTAssertEqual(timer.snapshot.phase, .countdown)
        _ = recorder.drain()

        timer.startNow(now: 5_000)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 1)
        XCTAssertEqual(timer.snapshot.remainingMillis, 180_000)
        XCTAssertEqual(recorder.drain(), [bell1])
    }

    func testDurationsAllowUpTo99Hours59Minutes59Seconds() {
        let maxDuration = 99 * 3600 + 59 * 60 + 59
        XCTAssertEqual(WorkoutConfig.maxDurationSeconds, maxDuration)
        let config = WorkoutConfig(
            roundSeconds: maxDuration,
            warningSeconds: WorkoutConfig.maxWarningSeconds,
            countdownSeconds: maxDuration,
            breakSeconds: maxDuration
        ).sanitized()
        XCTAssertEqual(config.roundSeconds, maxDuration)
        XCTAssertEqual(config.warningSeconds, WorkoutConfig.maxWarningSeconds)
        XCTAssertEqual(config.countdownSeconds, maxDuration)
        XCTAssertEqual(config.breakSeconds, maxDuration)
    }

    func testIntervalWarningFiresEveryNSecondsDuringRound() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 30,
            warningSeconds: 10,
            warningMode: .interval,
            countdownSeconds: 0,
            rounds: 1,
            breakSeconds: 0
        )

        timer.start(config: config, now: 0)
        XCTAssertEqual(recorder.drain(), [bell1])

        timer.tick(now: 9_999)
        XCTAssertTrue(recorder.cues.isEmpty)

        timer.tick(now: 10_000)
        XCTAssertEqual(recorder.drain(), [clapper2])

        timer.tick(now: 15_000)
        timer.tick(now: 19_999)
        XCTAssertTrue(recorder.cues.isEmpty)

        timer.tick(now: 20_000)
        XCTAssertEqual(recorder.drain(), [clapper2])

        // The final boundary is the closing bell, not a third clapper.
        timer.tick(now: 30_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(recorder.drain(), [bell5])
    }

    func testIntervalWarningResetsForEachRoundAndCanBeDisabled() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 20,
            warningSeconds: 5,
            warningMode: .interval,
            countdownSeconds: 0,
            rounds: 2,
            breakSeconds: 10
        )

        timer.start(config: config, now: 0)
        _ = recorder.drain()

        timer.tick(now: 5_000)
        timer.tick(now: 10_000)
        timer.tick(now: 15_000)
        XCTAssertEqual(recorder.drain(), [clapper2, clapper2, clapper2])

        timer.tick(now: 20_000) // rest starts
        timer.tick(now: 30_000) // round 2 starts
        XCTAssertEqual(recorder.drain(), [bell3, bell1])

        timer.tick(now: 35_000)
        XCTAssertEqual(recorder.drain(), [clapper2])

        let disabledRecorder = CueRecorder()
        let disabledTimer = makeTimer(disabledRecorder)
        var disabledConfig = config
        disabledConfig.warningSeconds = 0
        disabledConfig.rounds = 1
        disabledTimer.start(config: disabledConfig, now: 0)
        _ = disabledRecorder.drain()
        disabledTimer.tick(now: 5_000)
        disabledTimer.tick(now: 10_000)
        XCTAssertTrue(disabledRecorder.cues.isEmpty)
    }

    func testOneMoreRoundFromFinishedRestsThenRunsOneExtraRound() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 30,
            warningSeconds: 10,
            countdownSeconds: 0,
            rounds: 2,
            breakSeconds: 20
        )

        timer.start(config: config, now: 0)
        _ = recorder.drain()
        timer.tick(now: 30_000) // round 1 ends
        _ = recorder.drain()
        timer.tick(now: 50_000) // rest ends, round 2 starts
        _ = recorder.drain()
        timer.tick(now: 80_000) // round 2 ends
        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(recorder.drain(), [bell5])

        timer.oneMoreRound(now: 100_000)
        XCTAssertEqual(timer.snapshot.phase, .rest)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(timer.snapshot.totalRounds, 3)
        XCTAssertEqual(timer.snapshot.remainingMillis, 20_000)
        XCTAssertEqual(timer.snapshot.phaseDurationMillis, 20_000)
        XCTAssertTrue(timer.snapshot.isRunning)
        XCTAssertEqual(recorder.drain(), [bell3])

        timer.tick(now: 120_000)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 3)
        XCTAssertEqual(timer.snapshot.totalRounds, 3)
        XCTAssertEqual(timer.snapshot.remainingMillis, 30_000)
        XCTAssertEqual(recorder.drain(), [bell1])

        timer.tick(now: 150_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        XCTAssertEqual(timer.snapshot.round, 3)
        XCTAssertEqual(recorder.drain(), [bell5])
    }

    func testOneMoreRoundWithoutRestStartsExtraRoundImmediately() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        let config = WorkoutConfig(
            roundSeconds: 15,
            warningSeconds: 5,
            countdownSeconds: 0,
            rounds: 1,
            breakSeconds: 0
        )

        timer.start(config: config, now: 0)
        timer.tick(now: 15_000)
        XCTAssertEqual(timer.snapshot.phase, .finished)
        _ = recorder.drain()

        timer.oneMoreRound(now: 20_000)
        XCTAssertEqual(timer.snapshot.phase, .round)
        XCTAssertEqual(timer.snapshot.round, 2)
        XCTAssertEqual(timer.snapshot.totalRounds, 2)
        XCTAssertEqual(timer.snapshot.remainingMillis, 15_000)
        XCTAssertEqual(recorder.drain(), [bell3, bell1])
    }

    func testOneMoreRoundIsIgnoredUnlessFinished() {
        let recorder = CueRecorder()
        let timer = makeTimer(recorder)
        timer.start(config: standardConfig, now: 0)
        _ = recorder.drain()

        timer.oneMoreRound(now: 5_000)

        XCTAssertEqual(timer.snapshot.phase, .countdown)
        XCTAssertEqual(timer.snapshot.totalRounds, 5)
        XCTAssertTrue(recorder.cues.isEmpty)
    }
}
