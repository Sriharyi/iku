package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

private const val MINUTE = 60_000L

/** What happens when Android or an empty battery stops Iku in the middle of a walk. */
class WalkNoteTest {
    private val start = 5_000_000L
    private val today = LocalDate.of(2027, 1, 14)
    private val tomorrow = today.plusDays(1)
    private val walk = Walk(
        rounds = 3, paceMinutes = 3, Pace.FAST, BuzzStyle.CLASSIC,
        startedAt = start, startedClock = 1_800_000_000_000, day = today,
    )

    // After a restart of the phone, its clock has started again from 0.
    private val afterRestart = 20_000L

    private fun WalkNote.reopen(day: LocalDate) = reopen(day, afterRestart, BuzzStyle.CLASSIC)

    @Test
    fun `a note reads back the same, and anything else is skipped`() {
        val note = walk.note(start + 7 * MINUTE)
        assertEquals(note, WalkNote.decode(note.encode()))
        val text = note.encode()
        listOf(
            "", "1,2,3", text.dropLast(text.substringAfterLast(',').length), text.replace("FAST", "JOG"),
            text.replace("2027-01-14", "2027-13-14"), text.replace(",3,3,", ",9,3,"), text.replace(",3,3,", ",3,0,"),
        ).forEach { assertNull(it, WalkNote.decode(it)) }
    }

    @Test
    fun `a walk that was stopped waits, paused, at the last pace change`() {
        val found = walk.note(start + 9 * MINUTE).reopen(today) as WalkState.Active
        assertTrue(found.found)
        assertTrue(found.walk.isPaused)
        assertEquals(walk.progress(start + 9 * MINUTE), found.walk.progress(afterRestart))
    }

    @Test
    fun `it goes on from there, and is logged once under its first start time`() {
        val found = walk.note(start + 9 * MINUTE).reopen(today) as WalkState.Active
        val resumed = found.walk.resume(afterRestart + 5 * MINUTE)
        assertEquals(3, resumed.dueSignal(afterRestart + 5 * MINUTE))
        assertEquals(3 * MINUTE, resumed.msUntilSignal(4, afterRestart + 5 * MINUTE))

        val logged = resumed.logged(afterRestart + 14 * MINUTE)!!
        assertEquals(walk.startedClock, logged.startedAt)
        assertFalse(logged.endedEarly)
        assertEquals(walk.logged(start + 18 * MINUTE), logged)
    }

    @Test
    fun `a stop in the first minute is dropped`() {
        listOf(today, tomorrow).forEach { day ->
            assertEquals(WalkState.Ready, walk.note(start).reopen(day))
            assertEquals(WalkState.Ready, walk.note(start + MINUTE - 1).reopen(day))
        }
        assertTrue(walk.note(start + MINUTE).reopen(today) is WalkState.Active)
    }

    @Test
    fun `a stop while paused keeps the time of the pause`() {
        val paused = walk.pause(start + 4 * MINUTE)
        val found = paused.note(start + 60 * MINUTE).reopen(today) as WalkState.Active
        assertEquals(4 * MINUTE, found.walk.elapsed(afterRestart))
    }

    @Test
    fun `a stop at the very end is a finished walk`() {
        val done = walk.note(start + 18 * MINUTE).reopen(today) as WalkState.Done
        assertFalse(done.logged.endedEarly)
        assertFalse(done.foundLater)
        assertEquals(walk.logged(start + 18 * MINUTE), done.logged)
    }

    @Test
    fun `on a later day it has ended, for the day it started`() {
        val done = walk.note(start + 9 * MINUTE).reopen(tomorrow) as WalkState.Done
        assertTrue(done.foundLater)
        assertTrue(done.logged.endedEarly)
        assertEquals(LoggedWalk(walk.startedClock, 9 * MINUTE, 18 * MINUTE, rounds = 3, roundsDone = 1), done.logged)
        assertTrue((walk.note(start + 18 * MINUTE).reopen(tomorrow) as WalkState.Done).foundLater)
    }
}
