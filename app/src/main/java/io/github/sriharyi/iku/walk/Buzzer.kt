package io.github.sriharyi.iku.walk

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import io.github.sriharyi.iku.logic.Cue

/** Plays a [Cue] on the vibrator. */
class Buzzer(context: Context) {
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    private var playing: Cue? = null
    private var playingUntil = 0L

    val canVibrate: Boolean get() = vibrator.hasVibrator()
    val hasStrength: Boolean get() = vibrator.hasAmplitudeControl()

    fun play(cue: Cue, delayMs: Long = 0) {
        playing = cue
        playingUntil = SystemClock.elapsedRealtime() + delayMs + cue.lengthMs
        val wave = cue.waveform(delayMs)
        // -1 means play it once.
        val effect = if (hasStrength) {
            VibrationEffect.createWaveform(wave.timings, wave.amplitudes, -1)
        } else {
            VibrationEffect.createWaveform((listOf(delayMs) + cue.times).toLongArray(), -1)
        }
        // Alarm usage, because Android drops other vibrations from an app in the background.
        if (Build.VERSION.SDK_INT >= 33) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(
                effect,
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
            )
        }
    }

    /**
     * Android stops an app's vibration when the power button turns the screen off. If that cut a
     * buzz short, plays it again from the start, after a gap that keeps the two apart.
     * Returns how long the new one takes, or 0 if nothing was cut.
     */
    fun replayIfCut(): Long {
        val cue = playing
        if (cue == null || SystemClock.elapsedRealtime() >= playingUntil) return 0
        play(cue, REPLAY_GAP_MS)
        return REPLAY_GAP_MS + cue.lengthMs
    }

    fun stop() {
        playingUntil = 0
        vibrator.cancel()
    }

    private companion object {
        const val REPLAY_GAP_MS = 500L
    }
}
