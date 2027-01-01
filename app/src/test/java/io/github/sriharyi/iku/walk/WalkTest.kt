package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

private const val START = 5_000_000L
private const val SECOND = 1_000L
private const val MINUTE = 60 * SECOND

class WalkTest {
    private fun walk(rounds: Int, first: Pace = Pace.SLOW, paceMinutes: Int = 3) = Walk(
        rounds, paceMinutes, first, Cues(BuzzStyle.SIMPLE, vibration = true, sound = false),
        startedAt = START, startedClock = 1_800_000_000_000, day = LocalDate.of(2027, 1, 14),
    )

    /** Every number of rounds and minutes, started both slow and fast. */
    private fun everyWalk(check: (Walk) -> Unit) = ROUNDS.forEach { rounds ->
        PACE_MINUTES.forEach { minutes ->
            Pace.entries.forEach { first -> check(walk(rounds, first, minutes)) }
        }
    }

    @Test
    fun `a round is two parts, and every part and the end has a signal`() {
        assertEquals(listOf(6, 12, 18, 24, 30, 36, 42), ROUNDS.map { (walk(it).totalMs / MINUTE).toInt() })
        assertEquals(6 * MINUTE, walk(rounds = 3, paceMinutes = 1).totalMs)
        everyWalk { assertEquals(it.rounds * 2 + 1, it.signals.size) }
    }

    @Test
    fun `a slow start goes slow, fast, slow, and ends fast`() {
        val walk = walk(3, Pace.SLOW)
        val s = Signal.SLOW
        val f = Signal.FAST
        assertEquals(listOf(s, f, s, f, s, f, Signal.DONE), walk.signals.map { it.signal })
        assertEquals(Pace.FAST, walk.last)
    }

    @Test
    fun `a fast start goes fast, slow, fast, and ends slow`() {
        val walk = walk(3, Pace.FAST)
        val s = Signal.SLOW
        val f = Signal.FAST
        assertEquals(listOf(f, s, f, s, f, s, Signal.DONE), walk.signals.map { it.signal })
        assertEquals(Pace.SLOW, walk.last)
    }

    @Test
    fun `starts at the chosen pace in round 1 with everything left`() = everyWalk { walk ->
        assertEquals(
            Progress(0, walk.first, walk.first.other, walk.partMs, walk.totalMs, laps = 0f),
            walk.progress(START),
        )
        assertEquals(1, walk.progress(START).round)
        assertEquals(0, walk.dueSignal(START))
        assertEquals(PlannedSignal(0, walk.first.signal), walk.signals.first())
    }

    @Test
    fun `every change comes exactly on its mark`() = everyWalk { walk ->
        for (part in 1 until walk.parts) {
            val change = START + part * walk.partMs
            val pace = if (part % 2 == 0) walk.first else walk.last

            assertEquals(1, walk.progress(change - 1).partLeftMs)
            assertEquals(pace, walk.progress(change - 1).next)
            assertEquals(part - 1, walk.dueSignal(change - 1))

            assertEquals(pace, walk.progress(change).pace)
            assertEquals(part, walk.progress(change).part)
            assertEquals(part / 2 + 1, walk.progress(change).round)
            assertEquals(walk.partMs, walk.progress(change).partLeftMs)
            assertEquals(part / 2f, walk.progress(change).laps)
            assertEquals(part, walk.dueSignal(change))
            assertEquals(pace.signal, walk.signals[part].signal)
        }
    }

    @Test
    fun `ends on the other pace with the done signal`() = everyWalk { walk ->
        val end = START + walk.totalMs
        assertEquals(walk.last, walk.progress(end - 1).pace)
        assertEquals(null, walk.progress(end - 1).next)
        assertEquals(walk.rounds, walk.progress(end - 1).round)
        assertEquals(PlannedSignal(walk.totalMs, Signal.DONE), walk.signals.last())
        assertEquals(walk.signals.lastIndex - 1, walk.dueSignal(end - 1))
        assertEquals(walk.signals.lastIndex, walk.dueSignal(end))
        assertEquals(0, walk.progress(end + MINUTE).totalLeftMs)
        assertEquals(walk.rounds.toFloat(), walk.progress(end + MINUTE).laps)
    }

    @Test
    fun `a pause freezes the time left and moves later signals back by its length`() {
        val walk = walk(5)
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
        assertEquals(walk.signals.lastIndex, resumed.dueSignal(START + walk.totalMs + 50 * MINUTE))
    }

    @Test
    fun `several pauses add up`() {
        val walk = walk(5)
            .pause(START + 10 * SECOND).resume(START + 15 * SECOND)
            .pause(START + 40 * SECOND).resume(START + 60 * SECOND)
        assertEquals(35 * SECOND, walk.elapsed(START + 60 * SECOND))
    }

    @Test
    fun `pausing twice or resuming twice changes nothing`() {
        val paused = walk(5).pause(START + MINUTE)
        assertEquals(paused, paused.pause(START + 2 * MINUTE))
        val resumed = paused.resume(START + 2 * MINUTE)
        assertEquals(resumed, resumed.resume(START + 3 * MINUTE))
    }

    @Test
    fun `a signal woken up late still counts the next one from the start`() {
        val walk = walk(5)
        val late = START + 3 * MINUTE + 700
        assertEquals(1, walk.dueSignal(late))
        assertEquals(3 * MINUTE - 700, walk.msUntilSignal(2, late))
    }
}
