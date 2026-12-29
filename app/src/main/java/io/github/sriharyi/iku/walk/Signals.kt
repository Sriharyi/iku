package io.github.sriharyi.iku.walk

import android.content.Context
import io.github.sriharyi.iku.data.Choices
import io.github.sriharyi.iku.logic.BuzzStyle
import io.github.sriharyi.iku.logic.Cue
import io.github.sriharyi.iku.logic.Signal

/** Gives a signal the way the walker chose: by buzz, by tone, by both or by neither. */
class Signals(context: Context, private val choices: Choices) {
    val buzzer = Buzzer(context)
    private val beeper = Beeper(context)

    /** A phone without buzz strength has no Waves, even if a backup from another phone chose it. */
    val style: BuzzStyle
        get() = choices.style.takeIf { !it.needsStrength || buzzer.hasStrength } ?: BuzzStyle.SIMPLE

    /** Returns how long to stay awake for it. */
    fun play(signal: Signal): Long = play(style.cue(signal))

    fun play(cue: Cue): Long {
        stop()
        if (choices.vibration) buzzer.play(cue)
        if (choices.sound) beeper.play(cue)
        return cue.lengthMs + Beeper.AFTER_MS
    }

    fun stop() {
        buzzer.stop()
        beeper.stop()
    }
}
