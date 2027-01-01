package io.github.sriharyi.iku.walk

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.roundToInt

/** Plays a signal as a buzz, as tones, or both at the same time. */
class CuePlayer(context: Context) {
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
    private val tones = Tones(context)

    private var playing: Pair<Signal, Cues>? = null
    private var buzzingUntil = 0L

    val canVibrate: Boolean get() = vibrator.hasVibrator()

    /** Phones with only one strength can't play waves. */
    val styles: List<BuzzStyle> =
        BuzzStyle.entries.filter { it != BuzzStyle.WAVES || vibrator.hasAmplitudeControl() }

    /** The picked style, or Simple if this phone can't play it. */
    fun usable(picked: BuzzStyle) = if (picked in styles) picked else BuzzStyle.SIMPLE

    /** Returns how long it takes. */
    fun play(signal: Signal, cues: Cues, delayMs: Long = 0): Long {
        stop()
        playing = signal to cues
        val pattern = usable(cues.style).pattern(signal)
        val startTones = if (cues.sound) tones.prepare(pattern, delayMs) else null
        if (cues.vibration && canVibrate) {
            buzzingUntil = SystemClock.elapsedRealtime() + delayMs + pattern.lengthMs
            vibrate(effect(pattern, delayMs))
        }
        startTones?.invoke()
        return delayMs + pattern.lengthMs
    }

    private fun effect(pattern: Pattern, delayMs: Long): VibrationEffect {
        // -1 means play it once.
        if (!vibrator.hasAmplitudeControl()) {
            return VibrationEffect.createWaveform(longArrayOf(delayMs) + pattern.times, -1)
        }
        val steps = listOf(Step(delayMs, 0f)) + pattern.steps
        return VibrationEffect.createWaveform(
            steps.map { it.ms }.toLongArray(),
            steps.map { (it.strength * 255).roundToInt() }.toIntArray(),
            -1,
        )
    }

    private fun vibrate(effect: VibrationEffect) {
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
        val (signal, cues) = playing ?: return 0
        if (SystemClock.elapsedRealtime() >= buzzingUntil) return 0
        return play(signal, cues, REPLAY_GAP_MS)
    }

    fun stop() {
        buzzingUntil = 0
        vibrator.cancel()
        tones.stop()
    }

    private companion object {
        const val REPLAY_GAP_MS = 500L
    }
}
