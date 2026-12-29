package io.github.sriharyi.iku.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val START = 5_000_000L
private const val CLOCK = 1_800_000_000_000L
private const val SECOND = 1_000L
private const val MINUTE = 60 * SECOND

class WalkTest {
    private fun walk(rounds: Int = 3, first: Pace = Pace.SLOW, minutes: Int = 3) =
        Walk("a", rounds, minutes * MINUTE, first, startedAt = START, startedClock = CLOCK, day = 20_000)

    /** Every walk the settings allow. */
    private fun everyWalk(check: (Walk) -> Unit) {
        for (rounds in Walk.ROUNDS) for (minutes in Walk.MINUTES) Pace.entries.forEach { check(walk(rounds, it, minutes)) }
    }

    @Test
    fun `the standard walk is 18 minutes with 6 parts and 7 signals`() {
        assertEquals(18 * MINUTE, walk().totalMs)
        assertEquals(7, walk().signals.size)
    }

    @Test
    fun `the paces take turns and end on the other one`() {
        val s = Signal.SLOW
        val f = Signal.FAST
        assertEquals(listOf(s, f, s, f, s, f, Signal.DONE), walk().signals.map { it.signal })
        assertEquals(listOf(f, s, f, s, f, s, Signal.DONE), walk(first = Pace.FAST).signals.map { it.signal })
        everyWalk { assertEquals(it.first.other, it.last) }
    }

    @Test
    fun `starts at the chosen pace in round 1 with everything left`() = everyWalk { walk ->
        assertEquals(
            Progress(walk.first, walk.last, round = 1, part = 1, walk.paceMs, walk.totalMs, walkedMs = 0),
            walk.progress(START),
        )
        assertEquals(0, walk.dueSignal(START))
    }

    @Test
    fun `every change comes exactly on its mark`() = everyWalk { walk ->
        for (part in 1 until walk.parts) {
            val change = START + part * walk.paceMs
            val pace = if (part % 2 == 0) walk.first else walk.last

            assertEquals(1, walk.progress(change - 1).partLeftMs)
            assertEquals(part - 1, walk.dueSignal(change - 1))

            val progress = walk.progress(change)
            assertEquals(pace, progress.pace)
            assertEquals(part / 2 + 1, progress.round)
            assertEquals(part + 1, progress.part)
            assertEquals(if (part == walk.parts - 1) null else pace.other, progress.next)
            assertEquals(walk.paceMs, progress.partLeftMs)
            assertEquals(part, walk.dueSignal(change))
            assertEquals(pace.signal, walk.signals[part].signal)
        }
    }

    @Test
    fun `ends on the other pace with the done signal`() = everyWalk { walk ->
        val end = START + walk.totalMs
        assertEquals(walk.last, walk.progress(end - 1).pace)
        assertEquals(walk.rounds, walk.progress(end - 1).round)
        assertEquals(PlannedSignal(walk.totalMs, Signal.DONE), walk.signals.last())
        assertEquals(walk.signals.lastIndex - 1, walk.dueSignal(end - 1))
        assertEquals(walk.signals.lastIndex, walk.dueSignal(end))
        assertEquals(0, walk.progress(end + MINUTE).totalLeftMs)
    }

    @Test
    fun `a pause freezes the time left and moves later signals back by its length`() {
        val pausedAt = START + 4 * MINUTE
        val paused = walk().pause(pausedAt)
        assertEquals(2 * MINUTE, paused.progress(pausedAt + 50 * MINUTE).partLeftMs)

        val resumedAt = pausedAt + 50 * MINUTE
        val resumed = paused.resume(resumedAt)
        assertFalse(resumed.isPaused)
        assertEquals(paused.progress(pausedAt), resumed.progress(resumedAt))
        // No new signal on resume, and the next one is the full two minutes away.
        assertEquals(1, resumed.dueSignal(resumedAt))
        assertEquals(2 * MINUTE, resumed.msUntilSignal(2, resumedAt))
    }

    @Test
    fun `several pauses add up, and pausing or resuming twice changes nothing`() {
        val walk = walk()
            .pause(START + 10 * SECOND).resume(START + 15 * SECOND)
            .pause(START + 40 * SECOND).resume(START + 60 * SECOND)
        assertEquals(35 * SECOND, walk.elapsed(START + 60 * SECOND))
        val paused = walk().pause(START + MINUTE)
        assertEquals(paused, paused.pause(START + 2 * MINUTE))
        val resumed = paused.resume(START + 2 * MINUTE)
        assertEquals(resumed, resumed.resume(START + 3 * MINUTE))
    }

    @Test
    fun `a signal woken up late still counts the next one from the start`() {
        val late = START + 3 * MINUTE + 700
        assertEquals(1, walk().dueSignal(late))
        assertEquals(3 * MINUTE - 700, walk().msUntilSignal(2, late))
    }

    @Test
    fun `a finished walk is saved in full, however late the finish is noticed`() {
        val saved = walk().saved(START + 18 * MINUTE + 40)!!
        assertEquals(18 * MINUTE, saved.walkedMs)
        assertEquals(18 * MINUTE, saved.fullMs)
        assertEquals(3, saved.roundsDone)
        assertFalse(saved.endedEarly)
        assertTrue(saved.countsForDay)
        assertEquals(20_000, saved.day)
        assertEquals(CLOCK, saved.startedClock)
    }

    @Test
    fun `a pause is in the full time but not in the walking time`() {
        val walk = walk().pause(START + 4 * MINUTE).resume(START + 14 * MINUTE)
        val saved = walk.saved(START + 28 * MINUTE)!!
        assertEquals(18 * MINUTE, saved.walkedMs)
        assertEquals(28 * MINUTE, saved.fullMs)
        assertFalse(saved.endedEarly)
    }

    @Test
    fun `a day counts after one full round`() {
        val short = walk().pause(START + 6 * MINUTE - 1).saved(START + 9 * MINUTE)!!
        assertTrue(short.endedEarly)
        assertFalse(short.countsForDay)
        assertTrue(walk().pause(START + 6 * MINUTE).saved(START + 9 * MINUTE)!!.countsForDay)
    }

    @Test
    fun `under a minute is not saved`() {
        assertNull(walk().pause(START + MINUTE - 1).saved(START + 5 * MINUTE))
        assertEquals(MINUTE, walk().pause(START + MINUTE).saved(START + 5 * MINUTE)?.walkedMs)
    }

    @Test
    fun `after a short absence the walk just goes on`() {
        val now = START + 5 * MINUTE
        assertEquals(walk(), walk().restored(now - 20 * SECOND, sameBoot = true, now, CLOCK + 5 * MINUTE))
    }

    @Test
    fun `after a long absence it waits where it was last seen`() {
        val seen = START + 5 * MINUTE
        val back = walk().restored(seen, sameBoot = true, seen + 40 * MINUTE, CLOCK + 45 * MINUTE)
        assertTrue(back.isPaused)
        assertEquals(5 * MINUTE, back.elapsed(seen + 40 * MINUTE))
        assertEquals(45 * MINUTE, back.saved(seen + 40 * MINUTE)!!.fullMs)
    }

    @Test
    fun `after a restart it moves to the new clock and loses nothing`() {
        val before = walk().pause(START + 2 * MINUTE).resume(START + 3 * MINUTE)
        val seen = START + 8 * MINUTE
        val now = 40 * SECOND
        val back = before.restored(seen, sameBoot = false, now, CLOCK + 12 * MINUTE)
        assertTrue(back.isPaused)
        assertEquals(7 * MINUTE, back.elapsed(now))
        assertEquals(12 * MINUTE, back.saved(now)!!.fullMs)
        assertEquals("a", back.id)

        val on = back.resume(now + MINUTE)
        assertEquals(8 * MINUTE, on.elapsed(now + 2 * MINUTE))
        assertEquals(18 * MINUTE, on.saved(now + 12 * MINUTE)!!.walkedMs)
    }

    @Test
    fun `a clock that went backwards during a restart can't make time negative`() {
        val back = walk().restored(START + 8 * MINUTE, sameBoot = false, 5_000, CLOCK - 60 * MINUTE)
        assertEquals(8 * MINUTE, back.elapsed(5_000))
        assertEquals(8 * MINUTE, back.saved(5_000)!!.fullMs)
    }
}
