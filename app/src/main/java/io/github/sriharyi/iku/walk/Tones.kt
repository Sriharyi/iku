package io.github.sriharyi.iku.walk

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val RATE = 48_000
private const val FADE_IN_MS = 20f
private const val FADE_OUT_MS = 40f
private const val LOUDNESS = 0.8f

/**
 * Plays the tones of a pattern. They follow the music volume and are in the earphones too. The music gets
 * quieter for that moment and comes back by itself. It never stops.
 */
class Tones(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val quieterMusic = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()
    private var track: AudioTrack? = null
    private var musicIsQuieter = false

    /**
     * Gets everything ready and returns what starts the sound, so that it can start together with the
     * buzz. Null if Android says no, such as during a phone call. The buzz is there anyway.
     */
    fun prepare(pattern: Pattern, delayMs: Long): (() -> Unit)? {
        stop()
        musicIsQuieter = audio.requestAudioFocus(quieterMusic) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!musicIsQuieter) return null
        val samples = pattern.samples(RATE, delayMs)
        val ready = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
                .also {
                    it.write(samples, 0, samples.size)
                    // It is only ready to play if the whole sound fitted in.
                    check(it.state == AudioTrack.STATE_INITIALIZED)
                }
        }.getOrNull()
        track = ready
        // A little later than the last tone, since the sound needs a moment to get going.
        handler.postDelayed(::stop, delayMs + pattern.lengthMs + 300)
        return { ready?.play() }
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        track?.release()
        track = null
        if (musicIsQuieter) audio.abandonAudioFocusRequest(quieterMusic)
        musicIsQuieter = false
    }
}

/** The tones of a pattern as sound: plain sine waves that start and stop with the buzzes. */
internal fun Pattern.samples(rate: Int, delayMs: Long = 0): ShortArray {
    val perMs = rate / 1000
    val all = ShortArray(((delayMs + lengthMs) * perMs).toInt())
    for (buzz in buzzes) {
        val start = ((delayMs + buzz.startMs) * perMs).toInt()
        val count = (buzz.lengthMs * perMs).toInt()
        for (i in 0 until count) {
            val ms = i.toFloat() / perMs
            val fade = min(1f, min(ms / FADE_IN_MS, (buzz.lengthMs - ms) / FADE_OUT_MS))
            val swell = if (swells) sin(PI * i / count) else 1.0
            val wave = sin(2 * PI * buzz.hz * i / rate)
            all[start + i] = (wave * swell * fade * LOUDNESS * Short.MAX_VALUE).roundToInt().toShort()
        }
    }
    return all
}
