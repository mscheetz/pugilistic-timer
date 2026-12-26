package com.pugilistic.timer.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import com.pugilistic.timer.R

/** Shared strike cadence for sound cues and matching haptic feedback. */
internal object CueTiming {
    const val BELL_GAP_MILLIS = 420L
    const val CLAPPER_GAP_MILLIS = 125L
}

/** Plays the bell and clapper cues. Implementations must be safe to call from the main thread. */
interface SoundPlayer {
    /** Plays [strikes] bell strikes in a rhythmic sequence. */
    fun playBell(strikes: Int)

    /** Plays [strikes] wooden clapper strikes in quick succession. */
    fun playClapper(strikes: Int)

    /** Stops ringing sounds and cancels any strikes not yet played. */
    fun silence()

    fun release()
}

/**
 * SoundPool-backed player for the short synthesised cues in `res/raw`.
 *
 * Audio attributes intentionally use USAGE_MEDIA without requesting audio
 * focus: cues mix on top of whatever music or podcast the athlete is already
 * playing instead of pausing or ducking it.
 */
class AndroidSoundPlayer(context: Context) : SoundPlayer {

    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val pendingStrikes = mutableListOf<Runnable>()
    private val activeStreams = mutableSetOf<Int>()

    private val soundPool: SoundPool
    @Volatile
    private var bellSampleId = 0
    @Volatile
    private var clapperSampleId = 0
    @Volatile
    private var bellReady = false
    @Volatile
    private var clapperReady = false
    @Volatile
    private var released = false

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(attributes)
            .build()

        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                when (sampleId) {
                    bellSampleId -> bellReady = true
                    clapperSampleId -> clapperReady = true
                }
            }
        }

        bellSampleId = soundPool.load(appContext, R.raw.bell, 1)
        clapperSampleId = soundPool.load(appContext, R.raw.clapper, 1)
    }

    override fun playBell(strikes: Int) {
        playSequence(
            strikes = strikes,
            gapMillis = CueTiming.BELL_GAP_MILLIS,
            volume = 1f,
            sampleId = bellSampleId,
            isReady = { bellReady },
        )
    }

    override fun playClapper(strikes: Int) {
        playSequence(
            strikes = strikes,
            gapMillis = CueTiming.CLAPPER_GAP_MILLIS,
            volume = 0.95f,
            sampleId = clapperSampleId,
            isReady = { clapperReady },
        )
    }

    override fun silence() {
        pendingStrikes.forEach(handler::removeCallbacks)
        pendingStrikes.clear()
        activeStreams.forEach(soundPool::stop)
        activeStreams.clear()
    }

    override fun release() {
        silence()
        if (!released) {
            released = true
            soundPool.release()
        }
    }

    private fun playSequence(
        strikes: Int,
        gapMillis: Long,
        volume: Float,
        sampleId: Int,
        isReady: () -> Boolean,
    ) {
        // Deliberately do NOT silence existing sequences here. With zero rest
        // between rounds the triple bell and the next round's opening bell are
        // requested in the same tick; they must layer, not cut each other off.
        // Reset / new-workout / end explicitly send SoundCue.Silence instead.
        if (strikes <= 0 || released) return

        for (index in 0 until strikes) {
            if (index == 0) {
                playStrike(sampleId, isReady(), volume)
            } else {
                lateinit var strike: Runnable
                strike = Runnable {
                    pendingStrikes.remove(strike)
                    playStrike(sampleId, isReady(), volume)
                }
                pendingStrikes.add(strike)
                handler.postDelayed(strike, index * gapMillis)
            }
        }
    }

    private fun playStrike(sampleId: Int, ready: Boolean, volume: Float) {
        if (!ready || released || sampleId == 0) return
        val streamId = soundPool.play(sampleId, volume, volume, 1, 0, 1f)
        if (streamId != 0) {
            activeStreams.add(streamId)
        }
    }

    private companion object {
        const val MAX_STREAMS = 16
    }
}
