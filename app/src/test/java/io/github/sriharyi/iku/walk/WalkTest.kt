package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

private const val START = 5_000_000L
private const val SECOND = 1_000L
private const val MINUTE = 60 * SECOND

class WalkTest {
    private fun walk(length: WalkLength) = Walk(length, startedAt = START)

    @Test
    fun `lengths and signal counts match the spec`() {
        assertEquals(listOf(3, 5, 7), WalkLength.entries.map { it.rounds })
        assertEquals(listOf(18, 30, 42), WalkLength.entries.map { it.minutes })
        assertEquals(listOf(7, 11, 15), WalkLength.entries.map { it.signals.size })
    }

    @Test
    fun `starts fast in round 1 with everything left`() = WalkLength.entries.forEach { length ->
        assertEquals(
            Progress(Pace.FAST, round = 1, partLeftMs = 3 * MINUTE, totalLeftMs = length.totalMs),
            walk(length).progress(START),
        )
        assertEquals(0, walk(length).dueSignal(START))
        assertEquals(PlannedSignal(0, Signal.FAST), length.signals.first())
    }

    @Test
    fun `every change comes exactly on its three minute mark`() = WalkLength.entries.forEach { length ->
        val walk = walk(length)
        for (part in 1 until length.rounds * 2) {
            val change = START + part * 3 * MINUTE
            val pace = if (part % 2 == 0) Pace.FAST else Pace.SLOW
            val signal = if (part % 2 == 0) Signal.FAST else Signal.SLOW

            assertEquals(1, walk.progress(change - 1).partLeftMs)
            assertEquals(part - 1, walk.dueSignal(change - 1))

            assertEquals(pace, walk.progress(change).pace)
            assertEquals(part / 2 + 1, walk.progress(change).round)
            assertEquals(3 * MINUTE, walk.progress(change).partLeftMs)
            assertEquals(part, walk.dueSignal(change))
            assertEquals(signal, length.signals[part].signal)
        }
    }

    @Test
    fun `ends after a slow part with the done signal`() = WalkLength.entries.forEach { length ->
        val walk = walk(length)
        val end = START + length.totalMs
        assertEquals(Pace.SLOW, walk.progress(end - 1).pace)
        assertEquals(length.rounds, walk.progress(end - 1).round)
        assertEquals(PlannedSignal(length.totalMs, Signal.DONE), length.signals.last())
        assertEquals(length.signals.lastIndex - 1, walk.dueSignal(end - 1))
        assertEquals(length.signals.lastIndex, walk.dueSignal(end))
        assertEquals(0, walk.progress(end + MINUTE).totalLeftMs)
    }

    @Test
    fun `a pause freezes the time left and moves later signals back by its length`() =
        WalkLength.entries.forEach { length ->
            val pausedAt = START + 4 * MINUTE
            val paused = walk(length).pause(pausedAt)
            assertEquals(2 * MINUTE, paused.progress(pausedAt).partLeftMs)
            assertEquals(2 * MINUTE, paused.progress(pausedAt + 50 * MINUTE).partLeftMs)

            val resumedAt = pausedAt + 50 * MINUTE
            val resumed = paused.resume(resumedAt)
            assertFalse(resumed.isPaused)
            assertEquals(paused.progress(pausedAt), resumed.progress(resumedAt))
            // No new signal on resume, and the next one is the full two minutes away.
            assertEquals(1, resumed.dueSignal(resumedAt))
            assertEquals(2 * MINUTE, resumed.msUntilSignal(2, resumedAt))
            assertEquals(length.signals.lastIndex, resumed.dueSignal(START + length.totalMs + 50 * MINUTE))
        }

    @Test
    fun `several pauses add up`() {
        val walk = walk(WalkLength.STANDARD)
            .pause(START + 10 * SECOND).resume(START + 15 * SECOND)
            .pause(START + 40 * SECOND).resume(START + 60 * SECOND)
        assertEquals(35 * SECOND, walk.elapsed(START + 60 * SECOND))
    }

    @Test
    fun `pausing twice or resuming twice changes nothing`() {
        val paused = walk(WalkLength.STANDARD).pause(START + MINUTE)
        assertEquals(paused, paused.pause(START + 2 * MINUTE))
        val resumed = paused.resume(START + 2 * MINUTE)
        assertEquals(resumed, resumed.resume(START + 3 * MINUTE))
    }

    @Test
    fun `a signal woken up late still counts the next one from the start`() {
        val walk = walk(WalkLength.STANDARD)
        val late = START + 3 * MINUTE + 700
        assertEquals(1, walk.dueSignal(late))
        assertEquals(3 * MINUTE - 700, walk.msUntilSignal(2, late))
    }
}
