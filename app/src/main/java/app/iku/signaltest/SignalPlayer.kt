package app.iku.signaltest

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val SAMPLE_RATE = 44_100

private class Tone(val hz: Int, val seconds: Double)

/** Buzz and gap lengths in ms, starting with a buzz. Tune these on a real phone. */
private fun buzzes(signal: Signal): LongArray = when (signal) {
    Signal.FAST -> longArrayOf(180, 90, 180, 90, 180, 90, 180, 90, 180)
    Signal.SLOW -> longArrayOf(800, 250, 800)
    Signal.DONE -> longArrayOf(300, 150, 300, 150, 300, 150, 1200)
}

private fun tones(signal: Signal): List<Tone> = when (signal) {
    Signal.FAST -> listOf(1200, 1500, 1900, 1200, 1500, 1900).map { Tone(it, 0.16) }
    Signal.SLOW -> listOf(Tone(1000, 0.8), Tone(700, 1.0))
    Signal.DONE -> listOf(Tone(1000, 0.25), Tone(1250, 0.25), Tone(1500, 0.25), Tone(2000, 1.2))
}

/** Plays a signal's vibration and beep together. Use from the main thread. */
class SignalPlayer(context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(AudioManager::class.java)
    private val vibrator: Vibrator =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }

    // Navigation guidance follows the media volume, and goes to headphones when they are connected.
    private val beepAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(beepAttributes)
        .build()

    // Made ahead of time, so nothing slow happens at the moment of the signal.
    private val pcm = Signal.entries.associateWith { render(tones(it)) }
    private var track: AudioTrack? = null
    private val endBeep = Runnable {
        track?.release()
        track = null
        audio.abandonAudioFocusRequest(focus)
    }

    val hasVibrator: Boolean get() = vibrator.hasVibrator()

    fun play(signal: Signal, beep: Boolean) {
        vibrate(signal)
        val inCall = audio.mode != AudioManager.MODE_NORMAL
        if (beep && !inCall) beep(signal)
    }

    fun release() {
        handler.removeCallbacks(endBeep)
        endBeep.run()
    }

    private fun vibrate(signal: Signal) {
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

    private fun beep(signal: Signal) {
        release()
        val samples = pcm.getValue(signal)
        audio.requestAudioFocus(focus)
        track = AudioTrack.Builder()
            .setAudioAttributes(beepAttributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
            .also {
                it.write(samples, 0, samples.size)
                it.play()
            }
        handler.postDelayed(endBeep, samples.size * 1000L / SAMPLE_RATE + 300)
    }

    private fun render(tones: List<Tone>): ShortArray {
        val fade = SAMPLE_RATE / 100 // 10 ms at each end, so tones do not click
        return tones.flatMap { tone ->
            val n = (tone.seconds * SAMPLE_RATE).toInt()
            (0 until n).map { i ->
                val level = min(1.0, min(i, n - i).toDouble() / fade) * 0.8
                (sin(2 * PI * tone.hz * i / SAMPLE_RATE) * level * Short.MAX_VALUE).toInt().toShort()
            }
        }.toShortArray()
    }
}
