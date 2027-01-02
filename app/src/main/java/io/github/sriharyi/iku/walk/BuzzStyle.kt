package io.github.sriharyi.iku.walk

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** One buzz of a [Pattern], with the tone that goes with it when Sound is on. */
data class Buzz(
    val startMs: Long,
    val lengthMs: Long,
    /** From 0 to 1. */
    val strength: Float,
    val hz: Int,
)

/** A part of a pattern that Android plays at one strength. 0 is a gap. */
data class Step(val ms: Long, val strength: Float)

/**
 * What the walker feels at one signal. [times] has buzz and gap lengths in ms, and starts and ends with
 * a buzz. Every buzz has a tone of its own, in [tones], and can have a strength, in [strengths].
 */
class Pattern(
    val times: List<Long>,
    tones: List<Int>,
    strengths: List<Float> = tones.map { 1f },
    /** Each buzz grows and fades, like a wave. */
    val swells: Boolean = false,
) {
    val lengthMs = times.sum()

    val buzzes: List<Buzz> = times.indices.step(2).map { i ->
        Buzz(times.take(i).sum(), times[i], strengths[i / 2], tones[i / 2])
    }

    /** The pattern for a phone that can buzz softly and strongly. */
    val steps: List<Step> = times.flatMapIndexed { i, ms ->
        when {
            i % 2 == 1 -> listOf(Step(ms, 0f))
            swells -> wave((ms / WAVE_STEP_MS).toInt())
            else -> listOf(Step(ms, strengths[i / 2]))
        }
    }

    /**
     * Buzz and gap lengths in ms for a phone with only one strength. A wave is made of short buzzes there.
     * They get longer until they touch, then shorter again, so it still grows and fades.
     */
    val onOff: List<Long> = if (!swells) times else buildList {
        // A buzz has an even place in the list and a gap an odd one, so two of a kind become one.
        fun add(ms: Long, buzz: Boolean) {
            when {
                ms == 0L -> Unit
                (size % 2 == 1) == buzz -> this[lastIndex] += ms
                else -> add(ms)
            }
        }
        steps.forEach { step ->
            val buzzMs = if (step.strength == 0f) 0L else max(1, (step.strength * 5).roundToInt()) * step.ms / 5
            add(buzzMs, buzz = true)
            add(step.ms - buzzMs, buzz = false)
        }
    }

    private fun wave(count: Int) = List(count) { i ->
        Step(WAVE_STEP_MS, max(0.1, sin(PI * (i + 0.5) / count)).toFloat())
    }

    private companion object {
        const val WAVE_STEP_MS = 50L
    }
}

/**
 * The buzz pairs on offer. Change the numbers to retune how a signal feels, but keep Slow and Fast easy
 * to tell apart through a pocket: by how many buzzes there are, how long they are, or how fast they come.
 * Slow is always one low note, and the notes of Fast always climb.
 */
enum class BuzzStyle(private val slow: Pattern, private val fast: Pattern) {
    SIMPLE(
        slow = Pattern(listOf(800), listOf(LOW)),
        fast = Pattern(listOf(120, 100, 180, 100, 260), listOf(523, 659, 784), listOf(0.55f, 0.78f, 1f)),
    ),
    FOOTSTEPS(
        slow = Pattern(listOf(150, 750, 150, 750, 150), listOf(LOW, LOW, LOW)),
        fast = Pattern(
            listOf(150, 200, 150, 200, 150, 200, 150, 200, 150, 200, 150),
            listOf(523, 587, 659, 698, 784, 880),
        ),
    ),
    HEARTBEAT(
        slow = Pattern(listOf(180, 120, 180), listOf(LOW, LOW)),
        fast = Pattern(
            listOf(180, 120, 180, 450, 180, 120, 180, 450, 180, 120, 180),
            listOf(523, 523, 659, 659, 784, 784),
        ),
    ),
    GEARS(
        slow = Pattern(listOf(700, 500, 700), listOf(LOW, LOW)),
        fast = Pattern(listOf(140, 360, 140, 240, 140, 150, 140, 80, 140), listOf(523, 587, 659, 698, 784)),
    ),
    WAVES(
        slow = Pattern(listOf(1600), listOf(LOW), swells = true),
        fast = Pattern(listOf(400, 150, 400, 150, 400), listOf(523, 659, 784), swells = true),
    );

    fun pattern(signal: Signal): Pattern = when (signal) {
        Signal.SLOW -> slow
        Signal.FAST -> fast
        Signal.DONE -> DONE
    }

    private companion object {
        /** The same in every style, so the end of a walk is learned once. */
        val DONE = Pattern(listOf(300, 150, 300, 150, 300, 150, 1200), listOf(523, 523, 523, 784))
    }
}

private const val LOW = 330

/** How the walker wants to be told about a pace change. */
data class Cues(val style: BuzzStyle, val vibration: Boolean, val sound: Boolean)
