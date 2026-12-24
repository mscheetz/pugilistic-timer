package com.pugilistic.timer.timer

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide owner of the active workout. Bridges the pure [WorkoutTimer] to
 * real elapsed time, the main-thread ticker, and the sound player. The
 * foreground [TimerService] observes [state] to keep the notification, wake
 * lock, and service lifecycle in sync.
 */
class TimerController(
    private val soundPlayer: SoundPlayer,
    private val handler: Handler = Handler(Looper.getMainLooper()),
    private val clock: () -> Long = { SystemClock.elapsedRealtime() },
) {
    private val timer = WorkoutTimer(onCue = ::handleCue)
    private val _state = MutableStateFlow(timer.snapshot)
    val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

    private val tickRunnable = object : Runnable {
        override fun run() {
            timer.tick(clock())
            publish()
            if (timer.snapshot.isRunning) {
                handler.postDelayed(this, TICK_INTERVAL_MILLIS)
            }
        }
    }

    /** Starts a workout unless one is already active. Pending cue tails are silenced first. */
    fun start(config: WorkoutConfig) {
        if (timer.snapshot.isActive) return
        soundPlayer.silence()
        timer.start(config, clock())
        publish()
        scheduleTicker()
    }

    fun pause() {
        if (!timer.snapshot.isRunning) return
        timer.pause(clock())
        publish()
        if (!timer.snapshot.isRunning) {
            handler.removeCallbacks(tickRunnable)
        }
    }

    fun resume() {
        val current = timer.snapshot
        if (!current.isActive || !current.isPaused) return
        timer.resume(clock())
        publish()
        scheduleTicker()
    }

    /** Ends the workout (or dismisses a completed one) and returns to idle. */
    fun end() {
        handler.removeCallbacks(tickRunnable)
        timer.reset()
        publish()
    }

    /** Updates the idle preview while the athlete edits settings. */
    fun updateIdleConfig(config: WorkoutConfig) {
        if (timer.snapshot.phase != TimerPhase.IDLE) return
        timer.updateIdleConfig(config)
        publish()
    }

    private fun scheduleTicker() {
        handler.removeCallbacks(tickRunnable)
        handler.postDelayed(tickRunnable, TICK_INTERVAL_MILLIS)
    }

    private fun publish() {
        _state.value = timer.snapshot
    }

    private fun handleCue(cue: SoundCue) {
        when (cue) {
            is SoundCue.Bell -> soundPlayer.playBell(cue.strikes)
            is SoundCue.Clapper -> soundPlayer.playClapper(cue.strikes)
            SoundCue.Silence -> soundPlayer.silence()
        }
    }

    companion object {
        const val TICK_INTERVAL_MILLIS = 50L
    }
}
