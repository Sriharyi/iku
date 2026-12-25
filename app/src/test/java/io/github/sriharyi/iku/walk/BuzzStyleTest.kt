package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuzzStyleTest {
    private fun LongArray.buzzes() = filterIndexed { i, _ -> i % 2 == 0 }

    @Test
    fun `every pattern starts and ends with a buzz and has no empty step`() =
        BuzzStyle.entries.forEach { style ->
            Signal.entries.map(style::pattern).plus(style.sample).forEach {
                assertEquals("$style", 1, it.size % 2)
                assertTrue("$style", it.all { ms -> ms > 0 })
            }
        }

    @Test
    fun `fast, slow and done differ in number or length of buzzes, or in rhythm`() =
        BuzzStyle.entries.forEach { style ->
            val patterns = Signal.entries.map { style.pattern(it).toList() }
            assertEquals("$style", 3, patterns.distinct().size)
            val (fast, slow) = patterns
            val clear = fast.size != slow.size || fast.max() >= 2 * slow.max() || slow.max() >= 2 * fast.max() ||
                fast == slow.reversed()
            assertTrue("$style", clear)
        }

    @Test
    fun `no two styles are the same`() {
        assertEquals(BuzzStyle.entries.size, BuzzStyle.entries.map { it.sample.toList() }.distinct().size)
    }

    @Test
    fun `classic keeps the buzzes tested on a real walk`() {
        assertEquals(List(5) { 180L }, BuzzStyle.CLASSIC.pattern(Signal.FAST).buzzes())
        assertEquals(listOf(800L, 800L), BuzzStyle.CLASSIC.pattern(Signal.SLOW).buzzes())
    }

    @Test
    fun `a sample is fast, a break, then slow`() = BuzzStyle.entries.forEach { style ->
        val expected = style.pattern(Signal.FAST).toList() + BuzzStyle.SAMPLE_BREAK_MS +
            style.pattern(Signal.SLOW).toList()
        assertEquals(expected, style.sample.toList())
    }
}
