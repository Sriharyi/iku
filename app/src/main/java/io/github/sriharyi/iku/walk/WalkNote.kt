package io.github.sriharyi.iku.walk

import java.time.LocalDate

/**
 * What Iku writes down while a walk goes on, so that Android or an empty battery can't lose it. It is
 * written at the start, at every pace change, on pause and on resume, so at most one part is missing.
 */
data class WalkNote(
    val startedClock: Long,
    val day: LocalDate,
    val rounds: Int,
    val paceMinutes: Int,
    val first: Pace,
    val walkedMs: Long,
) {
    /** One line, so that it can't be half written. */
    fun encode(): String = listOf(startedClock, day, rounds, paceMinutes, first, walkedMs).joinToString(",")

    /**
     * What to show when Iku opens and finds this note, which means that the walk never ended. Nobody
     * can know what happened after it was written, so the walk waits there, paused. Once its day is
     * over, it has ended.
     */
    fun reopen(today: LocalDate, now: Long, style: BuzzStyle): WalkState {
        val walk = Walk(
            rounds, paceMinutes, first, style,
            startedAt = now - walkedMs,
            startedClock = startedClock,
            day = day,
            pausedAt = now,
        )
        val logged = walk.logged(now)
        val dayIsOver = today > day
        return when {
            logged == null -> WalkState.Ready
            logged.endedEarly && !dayIsOver -> WalkState.Active(walk, found = true)
            else -> WalkState.Done(walk, logged, foundLater = dayIsOver)
        }
    }

    companion object {
        /** Null if this is not something [encode] made. */
        fun decode(text: String): WalkNote? = runCatching {
            val (clock, day, rounds, minutes, first) = text.split(",")
            WalkNote(
                clock.toLong(),
                LocalDate.parse(day),
                rounds.toInt().also { require(it in ROUNDS) },
                minutes.toInt().also { require(it in PACE_MINUTES) },
                Pace.valueOf(first),
                text.substringAfterLast(",").toLong(),
            )
        }.getOrNull()
    }
}

fun Walk.note(now: Long) = WalkNote(startedClock, day, rounds, paceMinutes, first, elapsed(now))
