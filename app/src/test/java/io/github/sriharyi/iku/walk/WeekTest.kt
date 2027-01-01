package io.github.sriharyi.iku.walk

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.LocalDate
import java.time.ZoneId

class WeekTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val thursday = LocalDate.of(2027, 1, 14)

    private fun walk(day: LocalDate, hour: Int, roundsDone: Int = 3) = LoggedWalk(
        day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli(),
        walkedMs = 0, plannedMs = 0, rounds = 3, roundsDone = roundsDone,
    )

    private fun days(vararg walks: LoggedWalk) = weekOf(walks.toList(), thursday, zone).walkedOn

    @Test
    fun `a week runs from Monday to Sunday`() {
        val monday = LocalDate.of(2027, 1, 11)
        assertEquals(
            setOf(MONDAY, SUNDAY),
            days(walk(monday.minusDays(1), 23), walk(monday, 0), walk(monday.plusDays(6), 23), walk(monday.plusDays(7), 0)),
        )
    }

    @Test
    fun `two walks on one day are one day`() {
        assertEquals(setOf(THURSDAY), days(walk(thursday, 7), walk(thursday, 19)))
    }

    @Test
    fun `a day counts after one full round`() {
        assertEquals(emptySet<Any>(), days(walk(thursday, 7, roundsDone = 0)))
        assertEquals(setOf(THURSDAY), days(walk(thursday, 7, roundsDone = 1)))
    }
}
