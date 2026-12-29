package com.pugilistic.timer.timer

/** The phase of a workout. */
enum class TimerPhase {
    IDLE,
    COUNTDOWN,
    ROUND,
    BREAK,
    FINISHED,
}

/** How the warning clapper behaves during a round. */
enum class WarningMode(val storageKey: String) {
    /** Fire once N seconds before the round ends (the original behavior). */
    END_OF_ROUND("end_of_round"),

    /** Fire every N seconds from the start of the round. */
    INTERVAL("interval");

    companion object {
        fun fromStorage(value: String?): WarningMode =
            entries.firstOrNull { it.storageKey == value } ?: END_OF_ROUND
    }
}

/**
 * Everything that defines a workout. Values are sanitized by [sanitized] before
 * they are used, so bad data can never create a zero-length round or a warning
 * that fires at the opening bell.
 */
data class WorkoutConfig(
    val roundSeconds: Int = DEFAULT_ROUND_SECONDS,
    val warningSeconds: Int = DEFAULT_WARNING_SECONDS,
    /** Whether the warning fires before the round end or at a repeating interval. */
    val warningMode: WarningMode = WarningMode.END_OF_ROUND,
    val countdownSeconds: Int = DEFAULT_COUNTDOWN_SECONDS,
    val rounds: Int = DEFAULT_ROUNDS,
    val breakSeconds: Int = DEFAULT_BREAK_SECONDS,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = false,
    /** When true, rest between rounds is skipped entirely. */
    val skipRest: Boolean = false,
) {
    fun sanitized(): WorkoutConfig {
        val safeRound = roundSeconds.coerceIn(MIN_ROUND_SECONDS, MAX_ROUND_SECONDS)
        val maxWarning = (safeRound - MIN_WARNING_GAP_SECONDS)
            .coerceAtLeast(0)
            .coerceAtMost(MAX_WARNING_SECONDS)
        return WorkoutConfig(
            roundSeconds = safeRound,
            warningSeconds = warningSeconds.coerceIn(0, maxWarning),
            warningMode = warningMode,
            countdownSeconds = countdownSeconds.coerceIn(0, MAX_COUNTDOWN_SECONDS),
            rounds = rounds.coerceAtLeast(1),
            breakSeconds = breakSeconds.coerceIn(0, MAX_BREAK_SECONDS),
            soundEnabled = soundEnabled,
            vibrationEnabled = vibrationEnabled,
            skipRest = skipRest,
        )
    }

    companion object {
        const val DEFAULT_ROUND_SECONDS = 180
        const val DEFAULT_WARNING_SECONDS = 10
        const val DEFAULT_COUNTDOWN_SECONDS = 10
        const val DEFAULT_ROUNDS = 5
        const val DEFAULT_BREAK_SECONDS = 60

        const val MIN_ROUND_SECONDS = 15
        /** 99:59:59, matching the hours/minutes/seconds picker range. */
        const val MAX_DURATION_SECONDS = 99 * 3600 + 59 * 60 + 59
        const val MAX_ROUND_SECONDS = MAX_DURATION_SECONDS
        /** The clapper must have at least this much separation from the opening bell. */
        const val MIN_WARNING_GAP_SECONDS = 5
        const val MAX_WARNING_SECONDS = 60 * 60
        const val MAX_COUNTDOWN_SECONDS = MAX_DURATION_SECONDS
        const val MAX_BREAK_SECONDS = MAX_DURATION_SECONDS
    }
}

/** Immutable view of the timer at one instant. */
data class TimerSnapshot(
    val phase: TimerPhase = TimerPhase.IDLE,
    /** 0 before round one; otherwise the current (or most recently completed) round, 1-based. */
    val round: Int = 0,
    val remainingMillis: Long = WorkoutConfig.DEFAULT_ROUND_SECONDS * 1000L,
    val phaseDurationMillis: Long = WorkoutConfig.DEFAULT_ROUND_SECONDS * 1000L,
    val isPaused: Boolean = false,
    val config: WorkoutConfig = WorkoutConfig(),
) {
    val isActive: Boolean
        get() = phase == TimerPhase.COUNTDOWN || phase == TimerPhase.ROUND || phase == TimerPhase.BREAK

    val isRunning: Boolean
        get() = isActive && !isPaused

    val totalRounds: Int
        get() = config.rounds

    /** Fraction of the current phase still remaining, clamped to 0..1. */
    val remainingFraction: Float
        get() = if (phaseDurationMillis <= 0L) {
            0f
        } else {
            (remainingMillis.toFloat() / phaseDurationMillis.toFloat()).coerceIn(0f, 1f)
        }
}

/** Sounds the engine asks the platform layer to play. */
sealed interface SoundCue {
    data class Bell(val strikes: Int) : SoundCue
    data class Clapper(val strikes: Int) : SoundCue
    data object Silence : SoundCue
}

fun interface SoundCueSink {
    fun emit(cue: SoundCue)
}

/**
 * Pure, clock-agnostic workout state machine.
 *
 * Callers pass monotonic timestamps (elapsed realtime on Android). The timer
 * computes remaining time from phase deadlines rather than decrementing a
 * counter, so delayed ticks never cause the workout to drift. Overshoot across
 * phase boundaries is carried into the next phase, which also makes the class
 * fully deterministic in unit tests.
 */
class WorkoutTimer(
    initialConfig: WorkoutConfig = WorkoutConfig(),
    private val onCue: SoundCueSink = SoundCueSink {},
) {
    var snapshot: TimerSnapshot = idleSnapshot(initialConfig.sanitized())
        private set

    private var phaseEndsAtMillis: Long = 0L
    private var warningFired: Boolean = false
    private var lastIntervalWarningIndex: Long = 0L

    fun start(config: WorkoutConfig, now: Long) {
        if (snapshot.isActive) return

        val safe = config.sanitized()
        phaseEndsAtMillis = 0L
        warningFired = false
        lastIntervalWarningIndex = 0L
        snapshot = idleSnapshot(safe)

        if (safe.countdownSeconds > 0) {
            enterPhase(
                phase = TimerPhase.COUNTDOWN,
                round = 0,
                durationMillis = safe.countdownSeconds * 1000L,
                startsAtMillis = now,
            )
        } else {
            beginRound(round = 1, startsAtMillis = now)
        }
    }

    /**
     * Advances the timer to [now]. Safe to call at any frequency; a no-op while
     * idle, paused, or finished.
     */
    fun tick(now: Long) {
        var transitions = 0
        while (snapshot.isActive && !snapshot.isPaused && transitions++ < MAX_TRANSITIONS_PER_TICK) {
            if (now < phaseEndsAtMillis) {
                val remaining = phaseEndsAtMillis - now
                if (remaining != snapshot.remainingMillis) {
                    snapshot = snapshot.copy(remainingMillis = remaining)
                }
                maybeFireWarning(remaining)
                return
            }

            // The phase boundary happened at phaseEndsAtMillis. Any overshoot is
            // carried into the next phase by starting it at the boundary time.
            val boundaryMillis = phaseEndsAtMillis
            when (snapshot.phase) {
                TimerPhase.COUNTDOWN -> beginRound(round = 1, startsAtMillis = boundaryMillis)

                TimerPhase.BREAK -> beginRound(round = snapshot.round + 1, startsAtMillis = boundaryMillis)

                TimerPhase.ROUND -> {
                    if (snapshot.round >= snapshot.config.rounds) {
                        finishWorkout()
                        return
                    }
                    onCue.emit(SoundCue.Bell(strikes = 3))
                    val breakSeconds = snapshot.config.breakSeconds
                    if (!snapshot.config.skipRest && breakSeconds > 0) {
                        enterPhase(
                            phase = TimerPhase.BREAK,
                            round = snapshot.round,
                            durationMillis = breakSeconds * 1000L,
                            startsAtMillis = boundaryMillis,
                        )
                    } else {
                        beginRound(round = snapshot.round + 1, startsAtMillis = boundaryMillis)
                    }
                }

                else -> return
            }
        }
    }

    /** Freezes the countdown, round, or break. Remaining time is preserved. */
    fun pause(now: Long) {
        if (!snapshot.isActive || snapshot.isPaused) return

        // Catch up first so tapping pause exactly on a boundary lands in the
        // phase the user actually sees/hears.
        tick(now)
        if (!snapshot.isActive || snapshot.isPaused) return

        val remaining = (phaseEndsAtMillis - now).coerceAtLeast(0L)
        phaseEndsAtMillis = now + remaining
        snapshot = snapshot.copy(isPaused = true, remainingMillis = remaining)
    }

    /** Continues from the exact remaining time captured by [pause]. */
    fun resume(now: Long) {
        if (!snapshot.isActive || !snapshot.isPaused) return

        phaseEndsAtMillis = now + snapshot.remainingMillis
        snapshot = snapshot.copy(isPaused = false)
    }

    /** Ends the start countdown early and begins round 1 immediately. */
    fun startNow(now: Long) {
        if (snapshot.phase != TimerPhase.COUNTDOWN) return
        tick(now)
        if (snapshot.phase != TimerPhase.COUNTDOWN) return
        beginRound(round = 1, startsAtMillis = now)
    }

    /** Ends the current rest early and starts the next round immediately. */
    fun skipRest(now: Long) {
        if (snapshot.phase != TimerPhase.BREAK) return
        tick(now)
        if (snapshot.phase != TimerPhase.BREAK) return
        beginRound(round = snapshot.round + 1, startsAtMillis = now)
    }

    /**
     * Extends a finished workout by one round. The rest timer runs first using
     * the configured break length, then the extra round starts and finishes
     * normally. When rest is skipped or zero, the extra round starts immediately.
     */
    fun oneMoreRound(now: Long) {
        if (snapshot.phase != TimerPhase.FINISHED) return

        val extendedConfig = snapshot.config
            .copy(rounds = snapshot.round + 1)
            .sanitized()
        snapshot = snapshot.copy(config = extendedConfig)
        onCue.emit(SoundCue.Bell(strikes = 3))

        val breakSeconds = extendedConfig.breakSeconds
        if (!extendedConfig.skipRest && breakSeconds > 0) {
            enterPhase(
                phase = TimerPhase.BREAK,
                round = snapshot.round,
                durationMillis = breakSeconds * 1000L,
                startsAtMillis = now,
            )
        } else {
            beginRound(round = snapshot.round + 1, startsAtMillis = now)
        }
    }

    /**
     * Stops the workout and returns to idle. When [config] is omitted the last
     * used configuration is kept so the UI still has a sensible summary.
     */
    fun reset(config: WorkoutConfig? = null) {
        val shouldSilence = snapshot.phase != TimerPhase.IDLE
        val nextConfig = (config ?: snapshot.config).sanitized()
        phaseEndsAtMillis = 0L
        warningFired = false
        lastIntervalWarningIndex = 0L
        snapshot = idleSnapshot(nextConfig)
        if (shouldSilence) onCue.emit(SoundCue.Silence)
    }

    /** Keeps the idle preview in sync with settings while no workout is active. */
    fun updateIdleConfig(config: WorkoutConfig) {
        if (snapshot.phase == TimerPhase.IDLE) {
            snapshot = idleSnapshot(config.sanitized())
        }
    }

    private fun enterPhase(
        phase: TimerPhase,
        round: Int,
        durationMillis: Long,
        startsAtMillis: Long,
    ) {
        phaseEndsAtMillis = startsAtMillis + durationMillis
        warningFired = false
        lastIntervalWarningIndex = 0L
        snapshot = snapshot.copy(
            phase = phase,
            round = round,
            remainingMillis = durationMillis,
            phaseDurationMillis = durationMillis,
            isPaused = false,
        )
    }

    private fun beginRound(round: Int, startsAtMillis: Long) {
        enterPhase(
            phase = TimerPhase.ROUND,
            round = round,
            durationMillis = snapshot.config.roundSeconds * 1000L,
            startsAtMillis = startsAtMillis,
        )
        onCue.emit(SoundCue.Bell(strikes = 1))
    }

    private fun finishWorkout() {
        phaseEndsAtMillis = 0L
        snapshot = snapshot.copy(
            phase = TimerPhase.FINISHED,
            remainingMillis = 0L,
            phaseDurationMillis = 0L,
            isPaused = false,
        )
        onCue.emit(SoundCue.Bell(strikes = 5))
    }

    private fun maybeFireWarning(remainingMillis: Long) {
        val current = snapshot
        if (current.phase != TimerPhase.ROUND) return
        val warningMillis = current.config.warningSeconds * 1000L
        if (warningMillis <= 0L) return

        when (current.config.warningMode) {
            WarningMode.END_OF_ROUND -> {
                if (warningFired || remainingMillis > warningMillis) return
                warningFired = true
                onCue.emit(SoundCue.Clapper(strikes = 2))
            }

            WarningMode.INTERVAL -> {
                val elapsedMillis = (current.phaseDurationMillis - remainingMillis)
                    .coerceAtLeast(0L)
                val intervalIndex = elapsedMillis / warningMillis
                if (intervalIndex > lastIntervalWarningIndex) {
                    lastIntervalWarningIndex = intervalIndex
                    onCue.emit(SoundCue.Clapper(strikes = 2))
                }
            }
        }
    }

    private companion object {
        const val MAX_TRANSITIONS_PER_TICK = 1_000

        fun idleSnapshot(config: WorkoutConfig): TimerSnapshot {
            val roundMillis = config.roundSeconds * 1000L
            return TimerSnapshot(
                phase = TimerPhase.IDLE,
                round = 0,
                remainingMillis = roundMillis,
                phaseDurationMillis = roundMillis,
                isPaused = false,
                config = config,
            )
        }
    }
}
