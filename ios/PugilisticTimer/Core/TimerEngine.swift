import Foundation

/// How the warning clapper behaves during a round.
public enum WarningMode: String, CaseIterable, Codable, Sendable {
    /// Fire once N seconds before the round ends (the original behavior).
    case endOfRound = "end_of_round"
    /// Fire every N seconds from the start of the round.
    case interval = "interval"

    public static func fromStorage(_ value: String?) -> WarningMode {
        guard let value, let mode = WarningMode(rawValue: value) else { return .endOfRound }
        return mode
    }
}

/// The phase of a workout.
public enum TimerPhase: String, Sendable {
    case idle
    case countdown
    case round
    case rest
    case finished
}

/// Everything that defines a workout. Values are sanitized by `sanitized()`
/// before use, so bad data can never create a zero-length round or a warning
/// that fires at the opening bell.
public struct WorkoutConfig: Equatable, Sendable {
    public var roundSeconds: Int
    public var warningSeconds: Int
    /// Whether the warning fires before the round end or at a repeating interval.
    public var warningMode: WarningMode
    public var countdownSeconds: Int
    public var rounds: Int
    public var breakSeconds: Int
    public var soundEnabled: Bool
    public var vibrationEnabled: Bool
    /// When true, rest between rounds is skipped entirely.
    public var skipRest: Bool

    public init(
        roundSeconds: Int = WorkoutConfig.defaultRoundSeconds,
        warningSeconds: Int = WorkoutConfig.defaultWarningSeconds,
        warningMode: WarningMode = .endOfRound,
        countdownSeconds: Int = WorkoutConfig.defaultCountdownSeconds,
        rounds: Int = WorkoutConfig.defaultRounds,
        breakSeconds: Int = WorkoutConfig.defaultBreakSeconds,
        soundEnabled: Bool = true,
        vibrationEnabled: Bool = false,
        skipRest: Bool = false
    ) {
        self.roundSeconds = roundSeconds
        self.warningSeconds = warningSeconds
        self.warningMode = warningMode
        self.countdownSeconds = countdownSeconds
        self.rounds = rounds
        self.breakSeconds = breakSeconds
        self.soundEnabled = soundEnabled
        self.vibrationEnabled = vibrationEnabled
        self.skipRest = skipRest
    }

    public func sanitized() -> WorkoutConfig {
        let safeRound = min(max(roundSeconds, WorkoutConfig.minRoundSeconds), WorkoutConfig.maxRoundSeconds)
        let maxWarning = min(
            max(safeRound - WorkoutConfig.minWarningGapSeconds, 0),
            WorkoutConfig.maxWarningSeconds
        )
        return WorkoutConfig(
            roundSeconds: safeRound,
            warningSeconds: min(max(warningSeconds, 0), maxWarning),
            warningMode: warningMode,
            countdownSeconds: min(max(countdownSeconds, 0), WorkoutConfig.maxCountdownSeconds),
            rounds: max(rounds, 1),
            breakSeconds: min(max(breakSeconds, 0), WorkoutConfig.maxBreakSeconds),
            soundEnabled: soundEnabled,
            vibrationEnabled: vibrationEnabled,
            skipRest: skipRest
        )
    }

    public static let defaultRoundSeconds = 180
    public static let defaultWarningSeconds = 10
    public static let defaultCountdownSeconds = 10
    public static let defaultRounds = 5
    public static let defaultBreakSeconds = 60

    public static let minRoundSeconds = 15
    /// 99:59:59, matching the hours/minutes/seconds picker range.
    public static let maxDurationSeconds = 99 * 3600 + 59 * 60 + 59
    public static let maxRoundSeconds = maxDurationSeconds
    /// The clapper must have at least this much separation from the opening bell.
    public static let minWarningGapSeconds = 5
    public static let maxWarningSeconds = 60 * 60
    public static let maxCountdownSeconds = maxDurationSeconds
    public static let maxBreakSeconds = maxDurationSeconds
}

/// Immutable view of the timer at one instant.
public struct TimerSnapshot: Equatable, Sendable {
    public var phase: TimerPhase
    /// 0 before round one; otherwise the current (or most recently completed)
    /// round, 1-based.
    public var round: Int
    public var remainingMillis: Int64
    public var phaseDurationMillis: Int64
    public var isPaused: Bool
    public var config: WorkoutConfig

    public init(
        phase: TimerPhase = .idle,
        round: Int = 0,
        remainingMillis: Int64 = Int64(WorkoutConfig.defaultRoundSeconds) * 1000,
        phaseDurationMillis: Int64 = Int64(WorkoutConfig.defaultRoundSeconds) * 1000,
        isPaused: Bool = false,
        config: WorkoutConfig = WorkoutConfig()
    ) {
        self.phase = phase
        self.round = round
        self.remainingMillis = remainingMillis
        self.phaseDurationMillis = phaseDurationMillis
        self.isPaused = isPaused
        self.config = config
    }

    public var isActive: Bool {
        phase == .countdown || phase == .round || phase == .rest
    }

    public var isRunning: Bool {
        isActive && !isPaused
    }

    public var totalRounds: Int {
        config.rounds
    }

    /// Fraction of the current phase still remaining, clamped to 0...1.
    public var remainingFraction: Double {
        guard phaseDurationMillis > 0 else { return 0 }
        return min(max(Double(remainingMillis) / Double(phaseDurationMillis), 0), 1)
    }
}

/// Sounds the engine asks the platform layer to play.
public enum SoundCue: Equatable, Sendable {
    case bell(strikes: Int)
    case clapper(strikes: Int)
    case silence
}

/// Pure, clock-agnostic workout state machine.
///
/// Callers pass monotonic timestamps in milliseconds (`ProcessInfo.systemUptime`
/// on iOS). The timer computes remaining time from phase deadlines rather than
/// decrementing a counter, so delayed ticks never cause the workout to drift.
/// Overshoot across phase boundaries is carried into the next phase, which
/// also makes the class fully deterministic in unit tests.
public final class WorkoutTimer {
    public private(set) var snapshot: TimerSnapshot

    private var phaseEndsAtMillis: Int64 = 0
    private var warningFired = false
    private var lastIntervalWarningIndex: Int64 = 0
    private let onCue: (SoundCue) -> Void

    public init(
        initialConfig: WorkoutConfig = WorkoutConfig(),
        onCue: @escaping (SoundCue) -> Void = { _ in }
    ) {
        self.onCue = onCue
        self.snapshot = WorkoutTimer.idleSnapshot(initialConfig.sanitized())
    }

    public func start(config: WorkoutConfig, now: Int64) {
        guard !snapshot.isActive else { return }

        let safe = config.sanitized()
        phaseEndsAtMillis = 0
        warningFired = false
        lastIntervalWarningIndex = 0
        snapshot = WorkoutTimer.idleSnapshot(safe)

        if safe.countdownSeconds > 0 {
            enterPhase(
                phase: .countdown,
                round: 0,
                durationMillis: Int64(safe.countdownSeconds) * 1000,
                startsAtMillis: now
            )
        } else {
            beginRound(1, startsAtMillis: now)
        }
    }

    /// Advances the timer to `now`. Safe to call at any frequency; a no-op
    /// while idle, paused, or finished.
    public func tick(now: Int64) {
        var transitions = 0
        while snapshot.isActive && !snapshot.isPaused && transitions < WorkoutTimer.maxTransitionsPerTick {
            transitions += 1

            if now < phaseEndsAtMillis {
                let remaining = phaseEndsAtMillis - now
                if remaining != snapshot.remainingMillis {
                    snapshot.remainingMillis = remaining
                }
                maybeFireWarning(remainingMillis: remaining)
                return
            }

            // The phase boundary happened at phaseEndsAtMillis. Any overshoot
            // is carried into the next phase by starting it at the boundary.
            let boundaryMillis = phaseEndsAtMillis
            switch snapshot.phase {
            case .countdown:
                beginRound(1, startsAtMillis: boundaryMillis)

            case .rest:
                beginRound(snapshot.round + 1, startsAtMillis: boundaryMillis)

            case .round:
                if snapshot.round >= snapshot.config.rounds {
                    finishWorkout()
                    return
                }
                onCue(.bell(strikes: 3))
                let breakSeconds = snapshot.config.breakSeconds
                if !snapshot.config.skipRest && breakSeconds > 0 {
                    enterPhase(
                        phase: .rest,
                        round: snapshot.round,
                        durationMillis: Int64(breakSeconds) * 1000,
                        startsAtMillis: boundaryMillis
                    )
                } else {
                    beginRound(snapshot.round + 1, startsAtMillis: boundaryMillis)
                }

            default:
                return
            }
        }
    }

    /// Freezes the countdown, round, or rest. Remaining time is preserved.
    public func pause(now: Int64) {
        guard snapshot.isActive, !snapshot.isPaused else { return }

        // Catch up first so tapping pause exactly on a boundary lands in the
        // phase the athlete actually sees/hears.
        tick(now: now)
        guard snapshot.isActive, !snapshot.isPaused else { return }

        let remaining = max(phaseEndsAtMillis - now, 0)
        phaseEndsAtMillis = now + remaining
        snapshot.isPaused = true
        snapshot.remainingMillis = remaining
    }

    /// Continues from the exact remaining time captured by `pause`.
    public func resume(now: Int64) {
        guard snapshot.isActive, snapshot.isPaused else { return }

        phaseEndsAtMillis = now + snapshot.remainingMillis
        snapshot.isPaused = false
    }

    /// Ends the start countdown early and begins round 1 immediately.
    public func startNow(now: Int64) {
        guard snapshot.phase == .countdown else { return }
        tick(now: now)
        guard snapshot.phase == .countdown else { return }
        beginRound(1, startsAtMillis: now)
    }

    /// Ends the current rest early and starts the next round immediately.
    public func skipRest(now: Int64) {
        guard snapshot.phase == .rest else { return }
        tick(now: now)
        guard snapshot.phase == .rest else { return }
        beginRound(snapshot.round + 1, startsAtMillis: now)
    }

    /// Extends a finished workout by one round. The rest timer runs first using
    /// the configured break length, then the extra round starts and finishes
    /// normally. When rest is skipped or zero, the extra round starts immediately.
    public func oneMoreRound(now: Int64) {
        guard snapshot.phase == .finished else { return }

        var extendedConfig = snapshot.config
        extendedConfig.rounds = snapshot.round + 1
        extendedConfig = extendedConfig.sanitized()
        snapshot.config = extendedConfig
        onCue(.bell(strikes: 3))

        let breakSeconds = extendedConfig.breakSeconds
        if !extendedConfig.skipRest && breakSeconds > 0 {
            enterPhase(
                phase: .rest,
                round: snapshot.round,
                durationMillis: Int64(breakSeconds) * 1000,
                startsAtMillis: now
            )
        } else {
            beginRound(snapshot.round + 1, startsAtMillis: now)
        }
    }

    /// Stops the workout and returns to idle. When `config` is omitted the last
    /// used configuration is kept so the UI still has a sensible summary.
    public func reset(config: WorkoutConfig? = nil) {
        let shouldSilence = snapshot.phase != .idle
        let nextConfig = (config ?? snapshot.config).sanitized()
        phaseEndsAtMillis = 0
        warningFired = false
        lastIntervalWarningIndex = 0
        snapshot = WorkoutTimer.idleSnapshot(nextConfig)
        if shouldSilence { onCue(.silence) }
    }

    /// Keeps the idle preview in sync with settings while no workout is active.
    public func updateIdleConfig(_ config: WorkoutConfig) {
        guard snapshot.phase == .idle else { return }
        snapshot = WorkoutTimer.idleSnapshot(config.sanitized())
    }

    private func enterPhase(
        phase: TimerPhase,
        round: Int,
        durationMillis: Int64,
        startsAtMillis: Int64
    ) {
        phaseEndsAtMillis = startsAtMillis + durationMillis
        warningFired = false
        lastIntervalWarningIndex = 0
        snapshot.phase = phase
        snapshot.round = round
        snapshot.remainingMillis = durationMillis
        snapshot.phaseDurationMillis = durationMillis
        snapshot.isPaused = false
    }

    private func beginRound(_ round: Int, startsAtMillis: Int64) {
        enterPhase(
            phase: .round,
            round: round,
            durationMillis: Int64(snapshot.config.roundSeconds) * 1000,
            startsAtMillis: startsAtMillis
        )
        onCue(.bell(strikes: 1))
    }

    private func finishWorkout() {
        phaseEndsAtMillis = 0
        snapshot.phase = .finished
        snapshot.remainingMillis = 0
        snapshot.phaseDurationMillis = 0
        snapshot.isPaused = false
        onCue(.bell(strikes: 5))
    }

    private func maybeFireWarning(remainingMillis: Int64) {
        guard snapshot.phase == .round else { return }
        let warningMillis = Int64(snapshot.config.warningSeconds) * 1000
        guard warningMillis > 0 else { return }

        switch snapshot.config.warningMode {
        case .endOfRound:
            guard !warningFired, remainingMillis <= warningMillis else { return }
            warningFired = true
            onCue(.clapper(strikes: 2))

        case .interval:
            let elapsedMillis = max(snapshot.phaseDurationMillis - remainingMillis, 0)
            let intervalIndex = elapsedMillis / warningMillis
            guard intervalIndex > lastIntervalWarningIndex else { return }
            lastIntervalWarningIndex = intervalIndex
            onCue(.clapper(strikes: 2))
        }
    }

    private static let maxTransitionsPerTick = 1_000

    private static func idleSnapshot(_ config: WorkoutConfig) -> TimerSnapshot {
        let roundMillis = Int64(config.roundSeconds) * 1000
        return TimerSnapshot(
            phase: .idle,
            round: 0,
            remainingMillis: roundMillis,
            phaseDurationMillis: roundMillis,
            isPaused: false,
            config: config
        )
    }
}
