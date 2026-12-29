package io.github.sriharyi.iku.logic

/** A walk shorter than this was most likely a mistake, so it is not saved. */
const val MIN_SAVED_MS = 60_000L

/** A free walk of this long makes the day count: as long as one round of 3 minutes slow and 3 fast. */
const val FREE_DAY_MS = 6 * 60_000L

enum class WalkKind { INTERVAL, FREE }

/** A walk that is over. The route is kept beside it, because lists of walks don't need it. */
data class SavedWalk(
    val id: String,
    val kind: WalkKind,
    /** The date and time it started, in milliseconds since 1970. */
    val startedClock: Long,
    /** The day it counts for, in days since 1970: the day it started, where it started. */
    val day: Long,
    /** Time spent walking, without pauses and rests. */
    val walkedMs: Long,
    /** From start to finish. */
    val fullMs: Long,
    // Interval walks only
    val rounds: Int = 0,
    val roundsDone: Int = 0,
    val paceMs: Long = 0,
    val first: Pace = Pace.SLOW,
    // Free walks only
    /** Null if it had no GPS. */
    val distanceM: Double? = null,
    /** The part of [walkedMs] in which GPS measured the distance: what pace and speed are worked out from. */
    val measuredMs: Long = 0,
) {
    val endedEarly get() = kind == WalkKind.INTERVAL && roundsDone < rounds

    /** Whether its day counts for the weekly goal. */
    val countsForDay get() = if (kind == WalkKind.INTERVAL) roundsDone >= 1 else walkedMs >= FREE_DAY_MS

    val secondsPerKm: Double? get() = secondsPerKm(distanceM, measuredMs)
    val kmPerHour: Double? get() = secondsPerKm?.let { 3600 / it }
}

/** Null until there is enough distance for it to mean something. */
fun secondsPerKm(distanceM: Double?, measuredMs: Long): Double? =
    if (distanceM == null || distanceM < 50 || measuredMs <= 0) null else measuredMs / distanceM
