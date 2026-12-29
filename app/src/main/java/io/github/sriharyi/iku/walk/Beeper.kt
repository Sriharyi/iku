package io.github.sriharyi.iku.walk

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import io.github.sriharyi.iku.logic.Cue

/**
 * Plays the tones of a [Cue], over the walker's music. The tones follow the media volume, so they also work
 * in earphones, and Android turns the music down for that moment instead of stopping it.
 */
class Beeper(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val quieterMusic = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()
    private var track: AudioTrack? = null
    private val end = Runnable { stop() }

    fun play(cue: Cue) {
        stop()
        // During a phone call the buzz is enough.
        if (audio.mode != AudioManager.MODE_NORMAL) return
        val sound = cue.sound(RATE)
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(sound.size * 2)
            .build()
        this.track = track
        audio.requestAudioFocus(quieterMusic)
        track.write(sound, 0, sound.size)
        track.play()
        handler.postDelayed(end, cue.lengthMs + AFTER_MS)
    }

    fun stop() {
        handler.removeCallbacks(end)
        track?.release() ?: return
        track = null
        audio.abandonAudioFocusRequest(quieterMusic)
    }

    companion object {
        private const val RATE = 22_050

        /** Lets the last tone leave the speaker before the music comes back. */
        const val AFTER_MS = 300L
    }
}
