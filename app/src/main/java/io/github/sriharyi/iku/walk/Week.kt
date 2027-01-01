package io.github.sriharyi.iku.walk

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How many days a week the walker wants to walk. */
const val WEEKLY_GOAL = 4

/** The week that [today] is in, Monday first. */
data class Week(val today: LocalDate, val walkedOn: Set<DayOfWeek>)

/** A day counts after one full round. */
fun weekOf(walks: List<LoggedWalk>, today: LocalDate, zone: ZoneId): Week {
    val monday = today.with(DayOfWeek.MONDAY)
    val days = walks.filter { it.roundsDone >= 1 }
        .map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() }
        .filter { it >= monday && it < monday.plusWeeks(1) }
    return Week(today, days.map { it.dayOfWeek }.toSet())
}
