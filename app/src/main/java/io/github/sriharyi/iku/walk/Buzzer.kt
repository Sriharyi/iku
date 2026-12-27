package io.github.sriharyi.iku.walk

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Plays buzz patterns, from [BuzzStyle]. */
class Buzzer(context: Context) {
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }

    private var playing = longArrayOf()
    private var playingUntil = 0L

    val canVibrate: Boolean get() = vibrator.hasVibrator()

    fun play(pattern: LongArray, delayMs: Long = 0) {
        playing = pattern
        playingUntil = SystemClock.elapsedRealtime() + delayMs + pattern.sum()
        // -1 means play it once.
        val effect = VibrationEffect.createWaveform(longArrayOf(delayMs) + pattern, -1)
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
        if (SystemClock.elapsedRealtime() >= playingUntil) return 0
        play(playing, REPLAY_GAP_MS)
        return REPLAY_GAP_MS + playing.sum()
    }

    fun stop() {
        playingUntil = 0
        vibrator.cancel()
    }

    private companion object {
        const val REPLAY_GAP_MS = 500L
    }
}
