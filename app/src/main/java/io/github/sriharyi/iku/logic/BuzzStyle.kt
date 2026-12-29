package io.github.sriharyi.iku.logic

import kotlin.math.PI
import kotlin.math.sin

/**
 * One signal, as buzzes and the tones that go with them. A tone starts with its buzz and is just as long,
 * so the hand and the ear get the same beat.
 */
class Cue(
    /** Buzz and gap lengths in ms, starting and ending with a buzz. */
    val times: List<Long>,
    /** Hz, one for each buzz. */
    val tones: List<Int>,
    /** 0 to 1, one for each buzz. */
    val strengths: List<Double> = tones.map { 1.0 },
    /** Whether each buzz swells and fades. */
    val swells: Boolean = false,
) {
    val lengthMs = times.sum()

    /** What the vibrator plays: how long each step takes and how strong it is, from 0 to 255. */
    class Waveform(val timings: LongArray, val amplitudes: IntArray)

    fun waveform(delayMs: Long = 0): Waveform {
        val timings = mutableListOf(delayMs)
        val amplitudes = mutableListOf(0)
        times.forEachIndexed { i, ms ->
            if (i % 2 == 1) {
                timings += ms
                amplitudes += 0
            } else if (swells) {
                val steps = (ms / SWELL_STEP_MS).toInt()
                repeat(steps) { step ->
                    timings += SWELL_STEP_MS
                    amplitudes += amplitude(sin(PI * (step + 0.5) / steps).coerceAtLeast(0.1))
                }
            } else {
                timings += ms
                amplitudes += amplitude(strengths[i / 2])
            }
        }
        return Waveform(timings.toLongArray(), amplitudes.toIntArray())
    }

    /** The tones as sound samples: plain sine waves with soft edges, so they don't click. */
    fun sound(rate: Int): ShortArray {
        val samples = ShortArray((lengthMs * rate / 1000).toInt())
        var from = 0L
        times.forEachIndexed { i, ms ->
            if (i % 2 == 0) {
                val start = (from * rate / 1000).toInt()
                val count = (ms * rate / 1000).toInt().coerceAtMost(samples.size - start)
                for (n in 0 until count) {
                    val fadeIn = n * 1000.0 / rate / FADE_IN_MS
                    val fadeOut = (count - n) * 1000.0 / rate / FADE_OUT_MS
                    val swell = if (swells) sin(PI * n / count) else 1.0
                    val volume = minOf(1.0, fadeIn, fadeOut) * swell * LOUDNESS
                    samples[start + n] = (Short.MAX_VALUE * volume * sin(2 * PI * tones[i / 2] * n / rate)).toInt().toShort()
                }
            }
            from += ms
        }
        return samples
    }

    private fun amplitude(strength: Double) = (255 * strength).toInt().coerceIn(1, 255)

    private companion object {
        const val SWELL_STEP_MS = 50L
        const val FADE_IN_MS = 20.0
        const val FADE_OUT_MS = 40.0
        const val LOUDNESS = 0.7
    }
}

/**
 * The buzz styles on offer. Change the numbers to retune how a signal feels, but keep slow and fast easy to
 * tell apart: by how many buzzes there are, how long they are, or how fast they come.
 */
enum class BuzzStyle(val slow: Cue, val fast: Cue) {
    SIMPLE(
        slow = Cue(listOf(800), listOf(330)),
        fast = Cue(listOf(120, 100, 180, 100, 260), listOf(523, 659, 784), listOf(0.55, 0.78, 1.0)),
    ),
    FOOTSTEPS(
        slow = Cue(even(3, buzz = 150, gap = 750), low(3)),
        fast = Cue(even(6, buzz = 150, gap = 200), listOf(523, 587, 659, 698, 784, 880)),
    ),
    HEARTBEAT(
        slow = Cue(listOf(180, 120, 180), low(2)),
        fast = Cue(
            listOf(180, 120, 180, 450, 180, 120, 180, 450, 180, 120, 180),
            listOf(523, 523, 659, 659, 784, 784),
        ),
    ),
    GEARS(
        slow = Cue(listOf(700, 500, 700), low(2)),
        fast = Cue(listOf(140, 360, 140, 240, 140, 150, 140, 80, 140), listOf(523, 587, 659, 698, 784)),
    ),
    WAVES(
        slow = Cue(listOf(1600), low(1), swells = true),
        fast = Cue(listOf(400, 150, 400, 150, 400), listOf(523, 659, 784), swells = true),
    );

    /** A phone whose vibrator has only one strength can't play this one. */
    val needsStrength get() = slow.swells

    fun cue(signal: Signal): Cue = when (signal) {
        Signal.SLOW -> slow
        Signal.FAST -> fast
        Signal.DONE -> DONE
    }

    companion object {
        /** The same in every style, so "walk done" is learned once. */
        val DONE = Cue(listOf(300, 150, 300, 150, 300, 150, 1200), listOf(523, 523, 523, 784))
    }
}

/** [count] equal buzzes with equal gaps between them. */
private fun even(count: Int, buzz: Long, gap: Long) = List(count * 2 - 1) { if (it % 2 == 0) buzz else gap }

/** The low note that always means slow. */
private fun low(count: Int) = List(count) { 330 }
