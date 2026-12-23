package io.github.sriharyi.iku.walk

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Buzz and gap lengths in ms, starting with a buzz. Change these to retune how a signal feels. */
private fun buzzes(signal: Signal): LongArray = when (signal) {
    Signal.FAST -> longArrayOf(180, 90, 180, 90, 180, 90, 180, 90, 180)
    Signal.SLOW -> longArrayOf(800, 250, 800)
    Signal.DONE -> longArrayOf(300, 150, 300, 150, 300, 150, 1200)
}

class Buzzer(context: Context) {
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }

    val canVibrate: Boolean get() = vibrator.hasVibrator()

    fun play(signal: Signal) {
        // The leading 0 is how long to wait before the first buzz. -1 means play it once.
        val effect = VibrationEffect.createWaveform(longArrayOf(0) + buzzes(signal), -1)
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

    fun stop() = vibrator.cancel()
}
