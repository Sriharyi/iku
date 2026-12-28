package io.github.sriharyi.iku.walk

/** A walk shorter than this was most likely a mistake, so it is not logged. */
const val MIN_LOGGED_MS = 60_000L

/** A walk that is over, as the walk log keeps it. */
data class LoggedWalk(
    /** The date and time it started, in milliseconds since 1970. No two walks share one. */
    val startedAt: Long,
    /** Time spent walking, without the pauses. */
    val walkedMs: Long,
    val plannedMs: Long,
    val rounds: Int,
    /** Only rounds walked to their end. */
    val roundsDone: Int,
) {
    val endedEarly get() = walkedMs < plannedMs

    /** How it is saved: everything but [startedAt], which is the key. */
    fun encode(): String = listOf(walkedMs, plannedMs, rounds, roundsDone).joinToString(",")

    companion object {
        /** Null if this is not something [encode] made. */
        fun decode(key: String, value: String): LoggedWalk? {
            val startedAt = key.toLongOrNull() ?: return null
            val numbers = value.split(",").map { it.toLongOrNull() ?: return null }
            if (numbers.size != 4) return null
            return LoggedWalk(startedAt, numbers[0], numbers[1], numbers[2].toInt(), numbers[3].toInt())
        }
    }
}

/**
 * This walk as a log entry if it ended now, or null if it was too short to keep. [clock] is the date
 * and time at the same moment as [now].
 */
fun Walk.logged(now: Long, clock: Long): LoggedWalk? {
    val walked = elapsed(now)
    if (walked < MIN_LOGGED_MS) return null
    return LoggedWalk(
        startedAt = clock - (now - startedAt),
        walkedMs = walked,
        plannedMs = length.totalMs,
        rounds = length.rounds,
        roundsDone = (walked / (2 * PART_MS)).toInt(),
    )
}
