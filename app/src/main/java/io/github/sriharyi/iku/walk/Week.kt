package io.github.sriharyi.iku.walk

import java.time.DayOfWeek
import java.time.LocalDate

// The weekly goal and the streak. Plain Kotlin with no Android code, so unit tests can cover all of it.

/** What the walker can choose from. */
val GOALS = 1..7

/** How a week ended. It is kept, so a new goal or a deleted walk never changes an old week. */
data class WeekResult(val monday: LocalDate, val goal: Int, val met: Boolean) {
    /** How it is saved: everything but [monday], which is the key. */
    fun encode() = "$goal,$met"

    companion object {
        /** Null if this is not something [encode] made. */
        fun decode(monday: String, value: String): WeekResult? = runCatching {
            val (goal, met) = value.split(",")
            WeekResult(
                LocalDate.parse(monday).also { require(it == it.monday()) },
                goal.toInt().also { require(it in GOALS) },
                met.toBooleanStrict(),
            )
        }.getOrNull()
    }
}

/** The Monday of the week that this day is in. */
fun LocalDate.monday(): LocalDate = with(DayOfWeek.MONDAY)

private fun List<LoggedWalk>.daysIn(monday: LocalDate): Set<DayOfWeek> =
    filter { it.counts && it.day.monday() == monday }.map { it.day.dayOfWeek }.toSet()

/**
 * The result of every week that is over, from the first one Iku knows about. A week that has none yet gets
 * the goal of now. A week that was met stays met, and one that was missed can still be met by a walk that
 * turns up later.
 */
fun finishWeeks(
    known: List<WeekResult>,
    walks: List<LoggedWalk>,
    goal: Int,
    today: LocalDate,
): List<WeekResult> {
    val first = (known.map { it.monday } + walks.map { it.day.monday() }).minOrNull() ?: return known
    val byMonday = known.associateBy { it.monday }
    val walked = walks.groupBy { it.day.monday() }
    val finished = generateSequence(first) { it.plusWeeks(1) }.takeWhile { it < today.monday() }.map { monday ->
        val old = byMonday[monday]
        val goalThen = old?.goal ?: goal
        val days = walked[monday].orEmpty().daysIn(monday).size
        WeekResult(monday, goalThen, met = old?.met == true || days >= goalThen)
    }
    // Later weeks are only there if the date of the phone was wrong for a while. They wait for their time.
    return finished.toList() + known.filter { it.monday >= today.monday() }
}

/** The week that [today] is in, and how the streak is going. */
data class Week(
    val today: LocalDate,
    val walkedOn: Set<DayOfWeek>,
    val goal: Int,
    /** How many weeks the goal was met, this one too. A missed week adds nothing and takes nothing away. */
    val streak: Int,
    private val missedLastWeek: Boolean,
) {
    val met get() = walkedOn.size >= goal
    val daysToGo get() = (goal - walkedOn.size).coerceAtLeast(0)
    val onPause get() = streak > 0 && missedLastWeek && !met
}

fun weekOf(walks: List<LoggedWalk>, results: List<WeekResult>, goal: Int, today: LocalDate): Week {
    val monday = today.monday()
    val walkedOn = walks.daysIn(monday)
    val before = results.filter { it.monday < monday }
    return Week(
        today = today,
        walkedOn = walkedOn,
        goal = goal,
        streak = before.count { it.met } + if (walkedOn.size >= goal) 1 else 0,
        missedLastWeek = before.any { it.monday == monday.minusWeeks(1) && !it.met },
    )
}

/** True if the goal of this week is met, and would not be without [walk]. */
fun metGoalWith(
    walk: LoggedWalk,
    walks: List<LoggedWalk>,
    results: List<WeekResult>,
    goal: Int,
    today: LocalDate,
): Boolean {
    val others = walks.filter { it.startedAt != walk.startedAt }
    return weekOf(others + walk, results, goal, today).met && !weekOf(others, results, goal, today).met
}

/** One line in the Log. */
data class WeekLine(val monday: LocalDate, val walkedOn: Set<DayOfWeek>, val note: Note) {
    sealed interface Note {
        /** The goal was met, for the [streak]th time. */
        data class Met(val streak: Int) : Note

        /** The goal was missed, after it was met before. */
        data object OnPause : Note

        /** This week, as long as the goal is not met, and weeks that were missed before there was a streak. */
        data class Days(val walked: Int, val goal: Int) : Note

        /** Before the first walk. */
        data object None : Note
    }
}

/** The newest [count] weeks, this week first. */
fun weekLines(
    count: Int,
    walks: List<LoggedWalk>,
    results: List<WeekResult>,
    goal: Int,
    today: LocalDate,
): List<WeekLine> {
    val monday = today.monday()
    val now = weekOf(walks, results, goal, today)
    val thisWeek = WeekLine(
        monday,
        now.walkedOn,
        if (now.met) WeekLine.Note.Met(now.streak) else WeekLine.Note.Days(now.walkedOn.size, goal),
    )
    return listOf(thisWeek) + (1L until count).map { ago ->
        val then = monday.minusWeeks(ago)
        val result = results.find { it.monday == then }
        val streak = results.count { it.monday <= then && it.met }
        val walkedOn = walks.daysIn(then)
        val note = when {
            result == null -> WeekLine.Note.None
            result.met -> WeekLine.Note.Met(streak)
            streak > 0 -> WeekLine.Note.OnPause
            else -> WeekLine.Note.Days(walkedOn.size, result.goal)
        }
        WeekLine(then, walkedOn, note)
    }
}
