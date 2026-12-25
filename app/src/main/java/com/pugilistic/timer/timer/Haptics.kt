package com.pugilistic.timer.timer

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Plays optional vibration feedback for timer cues. */
interface Haptics {
    fun playBell(strikes: Int)
    fun playClapper()
    fun cancel()

    object None : Haptics {
        override fun playBell(strikes: Int) = Unit
        override fun playClapper() = Unit
        override fun cancel() = Unit
    }
}

class AndroidHaptics(context: Context) : Haptics {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }

    override fun playBell(strikes: Int) {
        val duration = when {
            strikes >= 5 -> 300L
            strikes >= 3 -> 180L
            else -> 80L
        }
        vibrateOneShot(duration)
    }

    override fun playClapper() {
        if (vibrator?.hasVibrator() != true) return
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0L, 40L, 50L, 40L), -1),
        )
    }

    override fun cancel() {
        vibrator?.cancel()
    }

    private fun vibrateOneShot(durationMillis: Long) {
        if (vibrator?.hasVibrator() != true) return
        vibrator.vibrate(
            VibrationEffect.createOneShot(
                durationMillis,
                VibrationEffect.DEFAULT_AMPLITUDE,
            ),
        )
    }
}
