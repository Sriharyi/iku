package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LoggedWalkTest {
    private val start = 5_000_000L
    private val clock = 1_800_000_000_000L
    private val minute = 60_000L
    private val walk = Walk(
        rounds = 3, paceMinutes = 3, Pace.SLOW, BuzzStyle.CLASSIC,
        startedAt = start, startedClock = clock, day = LocalDate.of(2027, 1, 14),
    )

    /** The entry for [walk] if it ends [after] ms from the start. */
    private fun end(walk: Walk, after: Long) = walk.logged(start + after)

    @Test
    fun `a finished walk is logged in full, even if the finish is noticed late`() {
        val logged = end(walk, 18 * minute + 40)!!
        assertFalse(logged.endedEarly)
        assertEquals(LoggedWalk(clock, 18 * minute, 18 * minute, rounds = 3, roundsDone = 3), logged)
    }

    @Test
    fun `pauses count as neither walking nor ending early`() {
        val paused = walk.pause(start + 4 * minute).resume(start + 14 * minute)
        val logged = end(paused, 28 * minute)!!
        assertFalse(logged.endedEarly)
        assertEquals(18 * minute, logged.walkedMs)
        assertEquals(clock, logged.startedAt)
    }

    @Test
    fun `a walk ended while paused keeps the time walked and the whole rounds`() {
        val logged = end(walk.pause(start + 7 * minute), 20 * minute)!!
        assertTrue(logged.endedEarly)
        assertEquals(LoggedWalk(clock, 7 * minute, 18 * minute, rounds = 3, roundsDone = 1), logged)
    }

    @Test
    fun `shorter parts make shorter rounds`() {
        val short = walk.copy(paceMinutes = 1)
        assertEquals(3, end(short.pause(start + 7 * minute), 7 * minute)?.roundsDone)
        assertEquals(1, end(short.pause(start + 3 * minute), 3 * minute)?.roundsDone)
    }

    @Test
    fun `under a minute is not logged`() {
        assertNull(end(walk.pause(start + minute - 1), 5 * minute))
        assertEquals(minute, end(walk.pause(start + minute), 5 * minute)?.walkedMs)
    }

    @Test
    fun `an entry reads back the same, and anything else is skipped`() {
        val logged = end(walk, 7 * minute)!!
        assertEquals(logged, LoggedWalk.decode(logged.startedAt.toString(), logged.encode()))
        assertNull(LoggedWalk.decode("soon", logged.encode()))
        assertNull(LoggedWalk.decode("1", "1,2,3"))
        assertNull(LoggedWalk.decode("1", "a,b,c,d"))
    }
}
