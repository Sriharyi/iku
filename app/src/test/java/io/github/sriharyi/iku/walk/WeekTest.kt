package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.LocalDate

class WeekTest {
    private val monday = LocalDate.of(2027, 1, 11)
    private val thursday = monday.plusDays(3)

    private fun walk(day: LocalDate, hour: Int = 7, roundsDone: Int = 3) = LoggedWalk(
        startedAt = day.toEpochDay() * 86_400_000 + hour * 3_600_000,
        day = day, walkedMs = 0, plannedMs = 0, rounds = 3, roundsDone = roundsDone,
    )

    /** Walks on the first [count] days of the week that was [weeksAgo]. */
    private fun days(weeksAgo: Long, count: Int) =
        List(count) { walk(monday.minusWeeks(weeksAgo).plusDays(it.toLong())) }

    private fun met(vararg weeksAgo: Long) = weeksAgo.map { WeekResult(monday.minusWeeks(it), goal = 4, met = true) }

    private fun week(walks: List<LoggedWalk>, known: List<WeekResult> = emptyList(), goal: Int = 4): Week =
        weekOf(walks, finishWeeks(known, walks, goal, thursday), goal, thursday)

    private fun notes(walks: List<LoggedWalk>, count: Int = 4) =
        weekLines(count, walks, finishWeeks(emptyList(), walks, 4, thursday), 4, thursday).map { it.note }

    // The days

    @Test
    fun `a week runs from Monday to Sunday`() {
        val walks = listOf(-1L, 0L, 6L, 7L).map { walk(monday.plusDays(it)) }
        assertEquals(setOf(MONDAY, SUNDAY), week(walks).walkedOn)
    }

    @Test
    fun `two walks on one day are one day`() {
        assertEquals(setOf(THURSDAY), week(listOf(walk(thursday, 7), walk(thursday, 19))).walkedOn)
    }

    @Test
    fun `a walk that ends early counts after one full round`() {
        assertEquals(emptySet<Any>(), week(listOf(walk(thursday, roundsDone = 0))).walkedOn)
        assertEquals(setOf(THURSDAY), week(listOf(walk(thursday, roundsDone = 1))).walkedOn)
    }

    // The streak

    @Test
    fun `no walks at all is no streak and no weeks`() {
        val week = week(emptyList())
        assertEquals(0, week.streak)
        assertFalse(week.onPause)
        assertEquals(emptyList<WeekResult>(), finishWeeks(emptyList(), emptyList(), 4, thursday))
        assertEquals(List(3) { WeekLine.Note.None }, notes(emptyList()).drop(1))
    }

    @Test
    fun `every week with enough days adds one, and this week too as soon as it has them`() {
        val before = days(2, 4) + days(1, 5)
        assertEquals(2, week(before).streak)
        assertEquals(2, week(before + days(0, 3)).streak)
        assertEquals(3, week(before + days(0, 4)).streak)
        assertEquals(3, week(before + days(0, 6)).streak)
    }

    @Test
    fun `a missed week puts the streak on pause and takes nothing away`() {
        val walks = days(3, 4) + days(2, 4) + days(1, 1) + days(0, 2)
        val week = week(walks)
        assertEquals(2, week.streak)
        assertTrue(week.onPause)
        assertEquals(2, week.daysToGo)
        val picked = week(walks + days(0, 4))
        assertEquals(3, picked.streak)
        assertFalse(picked.onPause)
    }

    @Test
    fun `weeks without any walk in between are missed weeks`() {
        val walks = days(5, 4)
        assertEquals(5, finishWeeks(emptyList(), walks, 4, thursday).size)
        assertEquals(1, week(walks).streak)
        assertTrue(week(walks).onPause)
    }

    @Test
    fun `missed weeks before the first streak are not a pause`() {
        val week = week(days(1, 2))
        assertEquals(0, week.streak)
        assertFalse(week.onPause)
    }

    // The results that are kept

    @Test
    fun `a new goal changes this week and no week that is over`() {
        val walks = days(1, 4) + days(0, 3)
        val known = finishWeeks(emptyList(), walks, goal = 4, thursday)
        val higher = finishWeeks(known, walks, goal = 7, thursday)
        assertEquals(known, higher)
        assertEquals(1, weekOf(walks, higher, goal = 7, thursday).streak)
        assertEquals(4, weekOf(walks, higher, goal = 7, thursday).daysToGo)
        assertEquals(2, weekOf(walks, finishWeeks(known, walks, 3, thursday), goal = 3, thursday).streak)
    }

    @Test
    fun `a week that was missed is not met later by a lower goal`() {
        val walks = days(1, 2)
        val known = finishWeeks(emptyList(), walks, goal = 4, thursday)
        assertEquals(0, weekOf(walks, finishWeeks(known, walks, 2, thursday), goal = 2, thursday).streak)
    }

    @Test
    fun `deleting a walk from an old week changes nothing about it`() {
        val walks = days(1, 4)
        val known = finishWeeks(emptyList(), walks, 4, thursday)
        assertEquals(known, finishWeeks(known, walks.drop(1), 4, thursday))
        assertEquals(known, finishWeeks(known, emptyList(), 4, thursday))
        assertEquals(1, week(emptyList(), known).streak)
    }

    @Test
    fun `deleting a walk from this week takes its day back`() {
        assertEquals(1, week(days(0, 4)).streak)
        assertEquals(0, week(days(0, 3)).streak)
    }

    @Test
    fun `a walk that is found later can still make its week`() {
        val known = finishWeeks(emptyList(), days(1, 3), 4, thursday)
        assertFalse(known.single().met)
        assertTrue(finishWeeks(known, days(1, 4), 4, thursday).single().met)
        // Also if that week is the first one Iku hears of.
        assertEquals(listOf(true, false), finishWeeks(known, days(2, 4) + days(1, 3), 4, thursday).map { it.met })
    }

    @Test
    fun `a wrong date on the phone for a while loses no result`() {
        val ahead = WeekResult(monday.plusWeeks(3), goal = 4, met = true)
        assertEquals(listOf(ahead), finishWeeks(listOf(ahead), emptyList(), 4, thursday))
        assertEquals(0, week(emptyList(), listOf(ahead)).streak)
    }

    @Test
    fun `a result reads back the same, and anything else is skipped`() {
        val result = met(1).single()
        assertEquals(result, WeekResult.decode(result.monday.toString(), result.encode()))
        assertNull(WeekResult.decode("2027-01-05", "4,true"))
        listOf("", "4", "0,true", "8,true", "4,yes").forEach { assertNull(it, WeekResult.decode("2027-01-04", it)) }
        // A walk in the same file is not a week.
        assertNull(WeekResult.decode("1800000000000", "1080000,1080000,3,3"))
    }

    // Goal met

    @Test
    fun `only the walk that makes the week meets the goal`() {
        val today = monday.plusDays(4)
        fun metWith(walk: LoggedWalk, others: List<LoggedWalk>) =
            metGoalWith(walk, others + walk, emptyList(), 4, today)
        assertTrue(metWith(walk(today), days(0, 3)))
        assertFalse(metWith(walk(today), days(0, 2)))
        assertFalse(metWith(walk(today), days(0, 4)))
        assertFalse(metWith(walk(today, hour = 19), days(0, 3) + walk(today)))
        assertFalse(metWith(walk(today, roundsDone = 0), days(0, 3)))
    }

    // The Log

    @Test
    fun `the Log counts the weeks and says which were missed`() {
        val walks = days(3, 2) + days(2, 4) + days(1, 1) + days(0, 2)
        assertEquals(
            listOf(
                WeekLine.Note.Days(2, 4), WeekLine.Note.OnPause, WeekLine.Note.Met(1), WeekLine.Note.Days(2, 4),
                WeekLine.Note.None,
            ),
            notes(walks, count = 5),
        )
        assertEquals(WeekLine.Note.Met(2), notes(walks + days(0, 4)).first())
    }
}
