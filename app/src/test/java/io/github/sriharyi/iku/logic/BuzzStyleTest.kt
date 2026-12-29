package io.github.sriharyi.iku.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BuzzStyleTest {
    private fun everyCue(check: (String, Cue) -> Unit) = BuzzStyle.entries.forEach { style ->
        Signal.entries.forEach { check("$style $it", style.cue(it)) }
    }

    @Test
    fun `there are exactly the five styles of the design`() =
        assertEquals(listOf("SIMPLE", "FOOTSTEPS", "HEARTBEAT", "GEARS", "WAVES"), BuzzStyle.entries.map { it.name })

    @Test
    fun `every cue starts and ends with a buzz, and every buzz has one tone and one strength`() = everyCue { name, cue ->
        assertEquals(name, 1, cue.times.size % 2)
        assertTrue(name, cue.times.all { it > 0 })
        assertEquals(name, cue.times.size / 2 + 1, cue.tones.size)
        assertEquals(name, cue.tones.size, cue.strengths.size)
    }

    @Test
    fun `slow, fast and done never have the same number of buzzes, and no two styles are the same`() {
        BuzzStyle.entries.forEach { style ->
            assertEquals("$style", 3, Signal.entries.map { style.cue(it).times }.distinct().size)
            assertTrue("$style", style.slow.tones.size != style.fast.tones.size)
        }
        assertEquals(5, BuzzStyle.entries.map { it.slow.times + it.fast.times }.distinct().size)
    }

    @Test
    fun `slow is one low note and fast never goes down`() = BuzzStyle.entries.forEach { style ->
        assertTrue("$style", style.slow.tones.all { it == 330 })
        assertEquals("$style", 523, style.fast.tones.first())
        assertEquals("$style", style.fast.tones.sorted(), style.fast.tones)
    }

    @Test
    fun `a waveform takes as long as its cue, and a delay only waits`() = everyCue { name, cue ->
        val wave = cue.waveform(delayMs = 500)
        assertEquals(name, cue.lengthMs + 500, wave.timings.sum())
        assertEquals(name, 500, wave.timings[0])
        assertEquals(name, 0, wave.amplitudes[0])
        assertEquals(name, wave.timings.size, wave.amplitudes.size)
        assertTrue(name, wave.amplitudes.all { it in 0..255 })
    }

    @Test
    fun `simple rises and waves swell`() {
        assertEquals(listOf(140, 198, 255), BuzzStyle.SIMPLE.fast.waveform().amplitudes.filter { it > 0 })
        val wave = BuzzStyle.WAVES.slow.waveform().amplitudes.drop(1)
        assertEquals(32, wave.size)
        assertEquals(wave, wave.reversed())
        assertTrue(wave.first() in 25..30 && wave[16] > 250)
    }

    @Test
    fun `tones start and stop with the buzzes and never click`() = everyCue { name, cue ->
        val rate = 22_050
        val sound = cue.sound(rate)
        assertEquals(name, (cue.lengthMs * rate / 1000).toInt(), sound.size)
        var from = 0L
        cue.times.forEachIndexed { i, ms ->
            val part = sound.slice((from * rate / 1000).toInt() + 1 until ((from + ms) * rate / 1000).toInt() - 1)
            if (i % 2 == 0) assertTrue(name, part.max() > 15_000) else assertTrue(name, part.all { it == 0.toShort() })
            from += ms
        }
        assertTrue(name, sound.toList().zipWithNext().all { (a, b) -> abs(a - b) < 7_000 })
    }
}
