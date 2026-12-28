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
    private val haptics: Haptics = Haptics.None,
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
        haptics.cancel()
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

    /** Ends the start countdown early and begins round 1. */
    fun startNow() {
        if (timer.snapshot.phase != TimerPhase.COUNTDOWN) return
        timer.startNow(clock())
        publish()
        scheduleTicker()
    }

    /** Ends the current rest early and starts the next round. */
    fun skipRest() {
        if (timer.snapshot.phase != TimerPhase.BREAK) return
        timer.skipRest(clock())
        publish()
        scheduleTicker()
    }

    /** Extends a finished workout with one more round after the rest timer. */
    fun oneMoreRound() {
        if (timer.snapshot.phase != TimerPhase.FINISHED) return
        soundPlayer.silence()
        haptics.cancel()
        timer.oneMoreRound(clock())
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
        val config = timer.snapshot.config
        when (cue) {
            is SoundCue.Bell -> {
                if (config.soundEnabled) soundPlayer.playBell(cue.strikes)
                if (config.vibrationEnabled) haptics.playBell(cue.strikes)
            }

            is SoundCue.Clapper -> {
                if (config.soundEnabled) soundPlayer.playClapper(cue.strikes)
                if (config.vibrationEnabled) haptics.playClapper(cue.strikes)
            }

            SoundCue.Silence -> {
                soundPlayer.silence()
                haptics.cancel()
            }
        }
    }

    companion object {
        const val TICK_INTERVAL_MILLIS = 50L
    }
}
