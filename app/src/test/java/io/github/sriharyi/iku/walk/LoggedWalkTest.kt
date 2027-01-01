package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class LoggedWalkTest {
    private val start = 5_000_000L
    private val clock = 1_800_000_000_000L
    private val minute = 60_000L
    private val day = LocalDate.of(2027, 1, 14)
    private val india = ZoneId.of("Asia/Kolkata")
    private val walk = Walk(
        rounds = 3, paceMinutes = 3, Pace.SLOW, Cues(BuzzStyle.SIMPLE, vibration = true, sound = false),
        startedAt = start, startedClock = clock, day = day,
    )

    /** The entry for [walk] if it ends [after] ms from the start. */
    private fun end(walk: Walk, after: Long) = walk.logged(start + after)

    @Test
    fun `a finished walk is logged in full, even if the finish is noticed late`() {
        val logged = end(walk, 18 * minute + 40)!!
        assertFalse(logged.endedEarly)
        assertEquals(LoggedWalk(clock, day, 18 * minute, 18 * minute, rounds = 3, roundsDone = 3), logged)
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
        assertEquals(LoggedWalk(clock, day, 7 * minute, 18 * minute, rounds = 3, roundsDone = 1), logged)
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
        val text = logged.encode()
        assertEquals(logged, LoggedWalk.decode(logged.startedAt.toString(), text, india))
        assertNull(LoggedWalk.decode("soon", text, india))
        listOf("", "1,2,3", "a,b,c,d", "1,2,3,4,today", "1,2,3,4,2027-01-14,6", "4,true").forEach {
            assertNull(it, LoggedWalk.decode("1", it, india))
        }
    }

    @Test
    fun `a trip to another time zone does not move a walk to another day`() {
        val logged = end(walk, 18 * minute)!!
        listOf("Asia/Kolkata", "Pacific/Auckland", "America/Los_Angeles").forEach {
            assertEquals(day, LoggedWalk.decode("$clock", logged.encode(), ZoneId.of(it))?.day)
        }
    }

    @Test
    fun `a walk from before days were saved gets the day it was here`() {
        // 13 January, 23:30 in India, which is still the afternoon of the 13th in London.
        val late = LocalDate.of(2027, 1, 13).atTime(23, 30).atZone(india).toInstant().toEpochMilli()
        val old = LoggedWalk.decode("$late", "1080000,1080000,3,3", india)
        assertEquals(LoggedWalk(late, LocalDate.of(2027, 1, 13), 18 * minute, 18 * minute, 3, 3), old)
    }
}
