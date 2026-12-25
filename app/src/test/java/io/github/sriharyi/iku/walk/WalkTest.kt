package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

private const val START = 5_000_000L
private const val SECOND = 1_000L
private const val MINUTE = 60 * SECOND

class WalkTest {
    private fun walk(length: WalkLength, first: Pace = Pace.SLOW) =
        Walk(length, first, BuzzStyle.CLASSIC, startedAt = START)

    /** Every length, started both slow and fast. */
    private fun everyWalk(check: (Walk) -> Unit) = WalkLength.entries.forEach { length ->
        Pace.entries.forEach { first -> check(walk(length, first)) }
    }

    @Test
    fun `lengths and signal counts match the spec`() {
        assertEquals(listOf(3, 5, 7), WalkLength.entries.map { it.rounds })
        assertEquals(listOf(18, 30, 42), WalkLength.entries.map { it.minutes })
        Pace.entries.forEach { first ->
            assertEquals(listOf(7, 11, 15), WalkLength.entries.map { walk(it, first).signals.size })
        }
    }

    @Test
    fun `a slow start goes slow, fast, slow, and ends fast`() {
        val walk = walk(WalkLength.SHORT, Pace.SLOW)
        val s = Signal.SLOW
        val f = Signal.FAST
        assertEquals(listOf(s, f, s, f, s, f, Signal.DONE), walk.signals.map { it.signal })
        assertEquals(Pace.FAST, walk.last)
    }

    @Test
    fun `a fast start goes fast, slow, fast, and ends slow`() {
        val walk = walk(WalkLength.SHORT, Pace.FAST)
        val s = Signal.SLOW
        val f = Signal.FAST
        assertEquals(listOf(f, s, f, s, f, s, Signal.DONE), walk.signals.map { it.signal })
        assertEquals(Pace.SLOW, walk.last)
    }

    @Test
    fun `starts at the chosen pace in round 1 with everything left`() = everyWalk { walk ->
        assertEquals(
            Progress(walk.first, round = 1, partLeftMs = 3 * MINUTE, totalLeftMs = walk.length.totalMs),
            walk.progress(START),
        )
        assertEquals(0, walk.dueSignal(START))
        assertEquals(PlannedSignal(0, walk.first.signal), walk.signals.first())
    }

    @Test
    fun `every change comes exactly on its three minute mark`() = everyWalk { walk ->
        for (part in 1 until walk.length.rounds * 2) {
            val change = START + part * 3 * MINUTE
            val pace = if (part % 2 == 0) walk.first else walk.last

            assertEquals(1, walk.progress(change - 1).partLeftMs)
            assertEquals(part - 1, walk.dueSignal(change - 1))

            assertEquals(pace, walk.progress(change).pace)
            assertEquals(part / 2 + 1, walk.progress(change).round)
            assertEquals(3 * MINUTE, walk.progress(change).partLeftMs)
            assertEquals(part, walk.dueSignal(change))
            assertEquals(pace.signal, walk.signals[part].signal)
        }
    }

    @Test
    fun `ends on the other pace with the done signal`() = everyWalk { walk ->
        val total = walk.length.totalMs
        val end = START + total
        assertEquals(walk.last, walk.progress(end - 1).pace)
        assertEquals(walk.length.rounds, walk.progress(end - 1).round)
        assertEquals(PlannedSignal(total, Signal.DONE), walk.signals.last())
        assertEquals(walk.signals.lastIndex - 1, walk.dueSignal(end - 1))
        assertEquals(walk.signals.lastIndex, walk.dueSignal(end))
        assertEquals(0, walk.progress(end + MINUTE).totalLeftMs)
    }

    @Test
    fun `a pause freezes the time left and moves later signals back by its length`() = everyWalk { walk ->
        val pausedAt = START + 4 * MINUTE
        val paused = walk.pause(pausedAt)
        assertEquals(2 * MINUTE, paused.progress(pausedAt).partLeftMs)
        assertEquals(2 * MINUTE, paused.progress(pausedAt + 50 * MINUTE).partLeftMs)

        val resumedAt = pausedAt + 50 * MINUTE
        val resumed = paused.resume(resumedAt)
        assertFalse(resumed.isPaused)
        assertEquals(paused.progress(pausedAt), resumed.progress(resumedAt))
        // No new signal on resume, and the next one is the full two minutes away.
        assertEquals(1, resumed.dueSignal(resumedAt))
        assertEquals(2 * MINUTE, resumed.msUntilSignal(2, resumedAt))
        assertEquals(walk.signals.lastIndex, resumed.dueSignal(START + walk.length.totalMs + 50 * MINUTE))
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
