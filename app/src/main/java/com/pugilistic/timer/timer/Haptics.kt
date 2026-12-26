package com.pugilistic.timer.timer

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Plays optional vibration feedback that mirrors the bell and clapper cues. */
interface Haptics {
    /** Vibrates once per bell strike, spaced to match the bell cadence. */
    fun playBell(strikes: Int)

    /** Vibrates once per clapper strike, spaced to match the clapper cadence. */
    fun playClapper(strikes: Int)

    fun cancel()

    object None : Haptics {
        override fun playBell(strikes: Int) = Unit
        override fun playClapper(strikes: Int) = Unit
        override fun cancel() = Unit
    }
}

class AndroidHaptics(context: Context) : Haptics {
    private val handler = Handler(Looper.getMainLooper())
    private val pendingPulses = mutableListOf<Runnable>()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }

    override fun playBell(strikes: Int) {
        playSequence(
            strikes = strikes,
            gapMillis = CueTiming.BELL_GAP_MILLIS,
            pulseMillis = BELL_PULSE_MILLIS,
        )
    }

    override fun playClapper(strikes: Int) {
        playSequence(
            strikes = strikes,
            gapMillis = CueTiming.CLAPPER_GAP_MILLIS,
            pulseMillis = CLAPPER_PULSE_MILLIS,
        )
    }

    override fun cancel() {
        pendingPulses.forEach(handler::removeCallbacks)
        pendingPulses.clear()
        vibrator?.cancel()
    }

    private fun playSequence(strikes: Int, gapMillis: Long, pulseMillis: Long) {
        if (strikes <= 0) return
        for (index in 0 until strikes) {
            if (index == 0) {
                vibratePulse(pulseMillis)
            } else {
                lateinit var pulse: Runnable
                pulse = Runnable {
                    pendingPulses.remove(pulse)
                    vibratePulse(pulseMillis)
                }
                pendingPulses.add(pulse)
                handler.postDelayed(pulse, index * gapMillis)
            }
        }
    }

    private fun vibratePulse(durationMillis: Long) {
        val target = vibrator ?: return
        if (!target.hasVibrator()) return
        target.vibrate(
            VibrationEffect.createOneShot(
                durationMillis,
                VibrationEffect.DEFAULT_AMPLITUDE,
            ),
        )
    }

    private companion object {
        const val BELL_PULSE_MILLIS = 180L
        const val CLAPPER_PULSE_MILLIS = 40L
    }
}
