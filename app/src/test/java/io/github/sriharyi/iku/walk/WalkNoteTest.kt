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
    private val cues = Cues(BuzzStyle.SIMPLE, vibration = true, sound = false)
    private val walk = Walk(
        rounds = 3, paceMinutes = 3, Pace.FAST, cues,
        startedAt = start, startedClock = 1_800_000_000_000, day = today,
    )

    // After a restart of the phone, its clock has started again from 0.
    private val afterRestart = 20_000L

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
    fun `what Walk done shows reads back the same, and anything else is skipped`() {
        val done = DoneNote(walk.note(start + 18 * MINUTE), foundLater = false, goalMet = true, shownOn = today)
        assertEquals(done, DoneNote.decode(done.encode()))
        listOf("", done.walk.encode(), done.encode().replace("true", "maybe"), done.encode() + "0").forEach {
            assertNull(it, DoneNote.decode(it))
        }
    }

    @Test
    fun `a walk that was stopped waits, paused, at the last pace change`() {
        val note = walk.note(start + 9 * MINUTE)
        assertEquals(Found.WAIT, note.found(today))
        val found = note.toWalk(afterRestart, cues)
        assertTrue(found.isPaused)
        assertEquals(walk.progress(start + 9 * MINUTE), found.progress(afterRestart))
    }

    @Test
    fun `it goes on from there, and is logged once under its first start time`() {
        val found = walk.note(start + 9 * MINUTE).toWalk(afterRestart, cues)
        val resumed = found.resume(afterRestart + 5 * MINUTE)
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
            assertEquals(Found.DROP, walk.note(start).found(day))
            assertEquals(Found.DROP, walk.note(start + MINUTE - 1).found(day))
        }
        assertEquals(Found.WAIT, walk.note(start + MINUTE).found(today))
    }

    @Test
    fun `a stop while paused keeps the time of the pause`() {
        val paused = walk.pause(start + 4 * MINUTE)
        val found = paused.note(start + 60 * MINUTE).toWalk(afterRestart, cues)
        assertEquals(4 * MINUTE, found.elapsed(afterRestart))
    }

    @Test
    fun `a stop at the very end is a finished walk`() {
        val note = walk.note(start + 18 * MINUTE)
        assertEquals(Found.SAVE, note.found(today))
        assertEquals(walk.logged(start + 18 * MINUTE), note.toWalk(afterRestart, cues).logged(afterRestart))
    }

    @Test
    fun `on a later day it has ended, for the day it started`() {
        val note = walk.note(start + 9 * MINUTE)
        assertEquals(Found.SAVE, note.found(tomorrow))
        assertEquals(
            LoggedWalk(walk.startedClock, today, 9 * MINUTE, 18 * MINUTE, rounds = 3, roundsDone = 1),
            note.toWalk(afterRestart, cues).logged(afterRestart),
        )
    }
}
