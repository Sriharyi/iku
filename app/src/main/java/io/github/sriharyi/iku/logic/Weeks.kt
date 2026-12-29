package io.github.sriharyi.iku.logic

/** What a finished week was. Kept, so a new goal or a deleted walk never changes an old week. */
data class WeekResult(
    /** The Monday it started, in days since 1970. */
    val monday: Long,
    val goal: Int,
    val met: Boolean,
)

/** One week, added up. */
data class Week(
    val monday: Long,
    /** Monday first: whether a walk made that day count. */
    val days: List<Boolean>,
    /** Monday first: walking time. */
    val dayMs: List<Long>,
    val walkedMs: Long,
    /** Null if no walk measured any. */
    val distanceM: Double?,
    val walks: Int,
    val goal: Int,
    val met: Boolean,
    /** Its place in the streak, or null if it added nothing. */
    val number: Int?,
    /** A missed week after the streak began. The streak waits; it loses nothing. */
    val onPause: Boolean,
) {
    val daysDone get() = days.count { it }
}

/** Weeks, goal and streak at one moment. */
data class Weeks(
    /** This week first, back to the week of the first walk or saved result. */
    val all: List<Week>,
    val today: Long,
    val anyWalks: Boolean,
) {
    val thisWeek get() = all.first()

    /** Weeks in which the goal was met, ever. Only grows. */
    val streak get() = all.count { it.met }

    /** Whether the last week was missed and this one has not picked the streak up yet. */
    val onPause get() = streak > 0 && !thisWeek.met && all.getOrNull(1)?.met == false
    val daysToGo get() = (thisWeek.goal - thisWeek.daysDone).coerceAtLeast(0)
}

/** 1970 began on a Thursday. */
fun mondayOf(day: Long): Long = day - Math.floorMod(day + 3, 7L)

fun weeksOf(walks: List<SavedWalk>, results: List<WeekResult>, goal: Int, today: Long): Weeks {
    val now = mondayOf(today)
    val byWeek = walks.groupBy { mondayOf(it.day) }
    val saved = results.associateBy { it.monday }
    // A walk from a phone whose clock ran ahead can be in the future. It waits there until its week comes.
    val oldest = (byWeek.keys + saved.keys).filter { it <= now }.minOrNull() ?: now
    var number = 0
    val all = (oldest..now step 7).map { monday ->
        val here = byWeek[monday].orEmpty()
        val days = List(7) { i -> here.any { it.day == monday + i && it.countsForDay } }
        val result = saved[monday]
        val weekGoal = result?.goal ?: goal
        val met = result?.met ?: (days.count { it } >= weekGoal)
        if (met) number++
        val measured = here.mapNotNull { it.distanceM }
        Week(
            monday = monday,
            days = days,
            dayMs = List(7) { i -> here.filter { it.day == monday + i }.sumOf { it.walkedMs } },
            walkedMs = here.sumOf { it.walkedMs },
            distanceM = if (measured.isEmpty()) null else measured.sum(),
            walks = here.size,
            goal = weekGoal,
            met = met,
            number = if (met) number else null,
            onPause = !met && number > 0 && monday < now,
        )
    }
    return Weeks(all.asReversed(), today, walks.isNotEmpty())
}

/**
 * The results to save now: finished weeks that have none yet, and saved weeks that a late or imported walk
 * has completed since. A result only ever gets better, so nothing a walker earned is taken back.
 */
fun resultsToSave(walks: List<SavedWalk>, results: List<WeekResult>, goal: Int, today: Long): List<WeekResult> {
    val saved = results.associateBy { it.monday }
    val days = walks.filter { it.countsForDay }.groupBy({ mondayOf(it.day) }, { it.day }).mapValues { it.value.toSet().size }
    return weeksOf(walks, results, goal, today).all.drop(1).mapNotNull { week ->
        val old = saved[week.monday]
        val done = days[week.monday] ?: 0
        when {
            old == null -> WeekResult(week.monday, goal, done >= goal)
            !old.met && done >= old.goal -> old.copy(met = true)
            else -> null
        }
    }
}
