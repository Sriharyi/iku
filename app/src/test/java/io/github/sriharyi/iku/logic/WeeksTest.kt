package io.github.sriharyi.iku.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WeeksTest {
    private val monday = LocalDate.of(2027, 1, 11).toEpochDay()
    private var made = 0

    private fun walk(day: Long, rounds: Int = 3, done: Int = rounds) =
        SavedWalk("w${made++}", WalkKind.INTERVAL, 0, day, done * 360_000L + 60_000, 2_000_000, rounds, done, 180_000)

    private fun free(day: Long, minutes: Int, metres: Double?) =
        SavedWalk("f${made++}", WalkKind.FREE, 0, day, minutes * 60_000L, 5_000_000, distanceM = metres)

    /** Walks on this many days of the week that starts at [monday]. */
    private fun week(monday: Long, days: Int) = (0 until days).map { walk(monday + it) }

    @Test
    fun `a week starts on Monday`() {
        for (day in 0L..30_000L) {
            val start = LocalDate.ofEpochDay(mondayOf(day))
            assertEquals(DayOfWeek.MONDAY, start.dayOfWeek)
            assertTrue(day - mondayOf(day) in 0..6)
        }
    }

    @Test
    fun `no walks at all`() {
        val weeks = weeksOf(emptyList(), emptyList(), 4, monday + 3)
        assertFalse(weeks.anyWalks)
        assertEquals(1, weeks.all.size)
        assertEquals(0, weeks.streak)
        assertFalse(weeks.onPause)
        assertEquals(emptyList<WeekResult>(), resultsToSave(emptyList(), emptyList(), 4, monday))
    }

    @Test
    fun `both kinds of walk add up in one week`() {
        val walks = listOf(walk(monday), free(monday, 30, 2_400.0), free(monday + 2, 20, null), walk(monday + 6))
        val week = weeksOf(walks, emptyList(), 4, monday + 6).thisWeek
        assertEquals(listOf(true, false, true, false, false, false, true), week.days)
        assertEquals((19 + 30 + 20 + 19) * 60_000L, week.walkedMs)
        assertEquals(49 * 60_000L, week.dayMs[0])
        assertEquals(2_400.0, week.distanceM!!, 0.0)
        assertEquals(4, week.walks)
        assertEquals(3, week.daysDone)
    }

    @Test
    fun `a walk that is too short is in the total but its day does not count`() {
        val week = weeksOf(listOf(walk(monday, done = 0), free(monday + 1, 5, 300.0)), emptyList(), 4, monday + 1).thisWeek
        assertEquals(0, week.daysDone)
        assertEquals(2, week.walks)
        assertEquals(6 * 60_000L, week.walkedMs)
    }

    @Test
    fun `two walks on one day count once`() =
        assertEquals(1, weeksOf(listOf(walk(monday), walk(monday)), emptyList(), 2, monday).thisWeek.daysDone)

    @Test
    fun `a missed week only pauses the streak, and meeting the goal picks it up`() {
        val walks = week(monday - 21, 4) + week(monday - 14, 4) + week(monday - 7, 2) + week(monday, 2)
        val weeks = weeksOf(walks, emptyList(), 4, monday + 3)
        assertEquals(2, weeks.streak)
        assertTrue(weeks.onPause)
        assertEquals(2, weeks.daysToGo)
        assertEquals(listOf(null, null, 2, 1), weeks.all.map { it.number })
        assertEquals(listOf(false, true, false, false), weeks.all.map { it.onPause })

        val met = weeksOf(walks + walk(monday + 2) + walk(monday + 3), emptyList(), 4, monday + 3)
        assertEquals(3, met.streak)
        assertFalse(met.onPause)
        assertEquals(3, met.thisWeek.number)
    }

    @Test
    fun `months without a walk lose nothing`() {
        val weeks = weeksOf(week(monday - 70, 5), emptyList(), 4, monday)
        assertEquals(1, weeks.streak)
        assertEquals(11, weeks.all.size)
        assertTrue(weeks.onPause)
    }

    @Test
    fun `a missed week before the first goal is not called a pause`() {
        val weeks = weeksOf(week(monday - 7, 1), emptyList(), 4, monday)
        assertFalse(weeks.onPause)
        assertFalse(weeks.all[1].onPause)
    }

    @Test
    fun `a new goal changes this week but no finished one`() {
        val walks = week(monday - 7, 3) + week(monday, 3)
        val saved = resultsToSave(walks, emptyList(), 3, monday + 2)
        assertEquals(listOf(WeekResult(monday - 7, 3, true)), saved)
        val harder = weeksOf(walks, saved, 5, monday + 2)
        assertEquals(1, harder.streak)
        assertEquals(3, harder.all[1].goal)
        assertFalse(harder.thisWeek.met)
        assertTrue(weeksOf(walks, saved, 3, monday + 2).thisWeek.met)
    }

    @Test
    fun `deleting an old walk keeps the week that was won`() {
        val walks = week(monday - 7, 4)
        val saved = resultsToSave(walks, emptyList(), 4, monday)
        val weeks = weeksOf(walks.drop(2), saved, 4, monday)
        assertEquals(1, weeks.streak)
        assertEquals(2, weeks.all[1].daysDone)
        assertEquals(emptyList<WeekResult>(), resultsToSave(walks.drop(2), saved, 4, monday))
    }

    @Test
    fun `a walk over midnight on Sunday can still complete its own week`() {
        val before = week(monday - 7, 3)
        val saved = resultsToSave(before, emptyList(), 4, monday)
        assertFalse(saved.single().met)
        val late = before + walk(monday - 1)
        assertEquals(listOf(WeekResult(monday - 7, 4, true)), resultsToSave(late, saved, 4, monday))
    }

    @Test
    fun `saving twice saves nothing new`() {
        val walks = week(monday - 21, 4) + week(monday - 7, 1)
        val saved = resultsToSave(walks, emptyList(), 4, monday)
        assertEquals(3, saved.size)
        assertEquals(emptyList<WeekResult>(), resultsToSave(walks, saved, 4, monday))
    }

    @Test
    fun `a walk dated in the future waits for its week`() {
        val weeks = weeksOf(listOf(walk(monday + 30)), emptyList(), 4, monday)
        assertEquals(1, weeks.all.size)
        assertEquals(0, weeks.thisWeek.walks)
        assertNull(weeks.thisWeek.distanceM)
    }
}
