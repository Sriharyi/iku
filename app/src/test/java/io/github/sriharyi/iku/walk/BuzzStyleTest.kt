package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuzzStyleTest {
    private fun everyPattern(check: (String, Pattern) -> Unit) = BuzzStyle.entries.forEach { style ->
        Signal.entries.forEach { check("$style $it", style.pattern(it)) }
    }

    @Test
    fun `every pattern starts and ends with a buzz, and every buzz has a tone`() = everyPattern { name, pattern ->
        assertEquals(name, 1, pattern.times.size % 2)
        assertTrue(name, pattern.times.all { it > 0 })
        assertEquals(name, pattern.times.size / 2 + 1, pattern.buzzes.size)
    }

    @Test
    fun `the steps take as long as the pattern and have a strength a phone can play`() =
        everyPattern { name, pattern ->
            assertEquals(name, pattern.lengthMs, pattern.steps.sumOf { it.ms })
            assertTrue(name, pattern.steps.all { it.strength in 0f..1f })
            // A buzz that is weaker than this can't be felt.
            assertTrue(name, pattern.steps.filter { it.strength > 0 }.all { it.strength >= 0.1f })
        }

    @Test
    fun `slow, fast and done differ in the number of buzzes or a lot in their length`() =
        BuzzStyle.entries.forEach { style ->
            val patterns = Signal.entries.map(style::pattern)
            for (a in patterns) for (b in patterns - a) {
                val longest = listOf(a, b).map { pattern -> pattern.buzzes.maxOf { it.lengthMs } }.sorted()
                assertTrue("$style", a.buzzes.size != b.buzzes.size || longest[1] >= 2 * longest[0])
            }
        }

    @Test
    fun `slow is always one low note, and fast always climbs`() = BuzzStyle.entries.forEach { style ->
        assertEquals("$style", setOf(330), style.pattern(Signal.SLOW).buzzes.map { it.hz }.toSet())
        val fast = style.pattern(Signal.FAST).buzzes.map { it.hz }
        assertEquals("$style", 523, fast.first())
        assertEquals("$style", fast.sorted(), fast)
        assertTrue("$style", fast.last() > fast.first())
    }

    @Test
    fun `no two styles are the same`() {
        val pairs = BuzzStyle.entries.map { it.pattern(Signal.SLOW).times to it.pattern(Signal.FAST).times }
        assertEquals(BuzzStyle.entries.size, pairs.distinct().size)
    }

    @Test
    fun `the end of a walk feels the same in every style`() {
        assertEquals(1, BuzzStyle.entries.map { it.pattern(Signal.DONE) }.distinct().size)
        assertEquals(listOf(300L, 150, 300, 150, 300, 150, 1200), BuzzStyle.SIMPLE.pattern(Signal.DONE).times)
    }

    @Test
    fun `in Simple, fast gets longer and stronger`() {
        val fast = BuzzStyle.SIMPLE.pattern(Signal.FAST)
        assertEquals(listOf(120L, 180L, 260L), fast.buzzes.map { it.lengthMs })
        assertEquals(listOf(0.55f, 0.78f, 1f), fast.buzzes.map { it.strength })
        assertEquals(listOf(0L, 220L, 500L), fast.buzzes.map { it.startMs })
    }

    @Test
    fun `a wave grows to the middle and fades again`() {
        val wave = BuzzStyle.WAVES.pattern(Signal.SLOW).steps
        assertEquals(List(32) { 50L }, wave.map { it.ms })
        val strengths = wave.map { it.strength }
        assertEquals(strengths.take(16), strengths.take(16).sorted())
        strengths.zip(strengths.reversed()).forEach { (a, b) -> assertEquals(a, b, 0.001f) }
        assertEquals(1f, strengths.max(), 0.01f)
    }

    @Test
    fun `with one strength, a wave is short buzzes that get longer, then shorter`() {
        fun parts(signal: Signal) = BuzzStyle.WAVES.pattern(signal).onOff
        val slow = parts(Signal.SLOW).filterIndexed { i, _ -> i % 2 == 0 }
        val top = slow.indexOf(slow.max())
        assertEquals(slow.take(top + 1).sorted(), slow.take(top + 1))
        assertEquals(slow.drop(top).sortedDescending(), slow.drop(top))
        assertTrue("$slow", slow.first() <= 20 && slow.last() <= 20 && slow.max() >= 400)
        // Three waves: three long buzzes with short ones around them.
        assertEquals(3, parts(Signal.FAST).filterIndexed { i, _ -> i % 2 == 0 }.count { it >= 100 })
    }

    @Test
    fun `with one strength, every pattern keeps its length and every other style its buzzes`() =
        everyPattern { name, pattern ->
            assertEquals(name, pattern.lengthMs.toDouble(), pattern.onOff.sum().toDouble(), 0.5)
            assertTrue(name, pattern.onOff.all { it >= 10 })
            if (!pattern.swells) assertEquals(name, pattern.times, pattern.onOff)
        }

    @Test
    fun `the tones are there just while it buzzes`() = everyPattern { name, pattern ->
        val rate = 48_000
        val delayMs = 500L
        val sound = pattern.samples(rate, delayMs)
        val perMs = rate / 1000
        assertEquals(name, ((delayMs + pattern.lengthMs) * perMs).toInt(), sound.size)
        for (ms in 0 until sound.size / perMs) {
            val loud = (ms * perMs until (ms + 1) * perMs).any { sound[it].toInt() != 0 }
            val buzzing = pattern.buzzes.any { ms - delayMs in it.startMs until it.startMs + it.lengthMs }
            if (!buzzing) assertTrue("$name at $ms ms", !loud)
        }
        // Loud in the middle of each buzz, and quiet where it starts and ends, so it doesn't click.
        for (buzz in pattern.buzzes) {
            val middle = ((delayMs + buzz.startMs + buzz.lengthMs / 2) * perMs).toInt()
            assertTrue(name, (middle until middle + 10 * perMs).maxOf { sound[it].toInt() } > Short.MAX_VALUE / 2)
            val start = ((delayMs + buzz.startMs) * perMs).toInt()
            val end = start + (buzz.lengthMs * perMs).toInt()
            assertTrue(name, sound[start].toInt() == 0 && kotlin.math.abs(sound[end - 1].toInt()) < 200)
        }
    }
}
