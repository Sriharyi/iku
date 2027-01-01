package io.github.sriharyi.iku.walk

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A walk shorter than this was most likely a mistake, so it is not logged. */
const val MIN_LOGGED_MS = MINUTE_MS

/** A walk that is over, as the walk log keeps it. */
data class LoggedWalk(
    /** The date and time it started, in milliseconds since 1970. No two walks share one. */
    val startedAt: Long,
    /** The day it started, where the walker was. A trip to another time zone never moves it. */
    val day: LocalDate,
    /** Time spent walking, without the pauses. */
    val walkedMs: Long,
    val plannedMs: Long,
    val rounds: Int,
    /** Only rounds walked to their end. */
    val roundsDone: Int,
) {
    val endedEarly get() = walkedMs < plannedMs

    /** A day counts after one full round. */
    val counts get() = roundsDone >= 1

    /** How it is saved: everything but [startedAt], which is the key. */
    fun encode(): String = listOf(walkedMs, plannedMs, rounds, roundsDone, day).joinToString(",")

    companion object {
        /**
         * Null if this is not something [encode] made. Until 1.2.0 the day was not saved, so for those
         * walks it is worked out with the time zone of the phone.
         */
        fun decode(key: String, value: String, zone: ZoneId): LoggedWalk? = runCatching {
            val startedAt = key.toLong()
            val parts = value.split(",")
            require(parts.size in 4..5)
            val day = parts.getOrNull(4)?.let(LocalDate::parse)
                ?: Instant.ofEpochMilli(startedAt).atZone(zone).toLocalDate()
            LoggedWalk(startedAt, day, parts[0].toLong(), parts[1].toLong(), parts[2].toInt(), parts[3].toInt())
        }.getOrNull()
    }
}

/** This walk as a log entry if it ended now, or null if it was too short to keep. */
fun Walk.logged(now: Long): LoggedWalk? {
    val walked = elapsed(now)
    if (walked < MIN_LOGGED_MS) return null
    return LoggedWalk(
        startedAt = startedClock,
        day = day,
        walkedMs = walked,
        plannedMs = totalMs,
        rounds = rounds,
        roundsDone = (walked / (2 * partMs)).toInt(),
    )
}
