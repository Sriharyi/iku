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

    /** The walk as it was then, paused. */
    fun toWalk(now: Long, cues: Cues) = Walk(
        rounds, paceMinutes, first, cues,
        startedAt = now - walkedMs,
        startedClock = startedClock,
        day = day,
        pausedAt = now,
    )

    companion object {
        /** Null if this is not something [encode] made. */
        fun decode(text: String): WalkNote? = runCatching {
            val parts = text.split(",")
            require(parts.size == 6)
            WalkNote(
                parts[0].toLong(),
                LocalDate.parse(parts[1]),
                parts[2].toInt().also { require(it in ROUNDS) },
                parts[3].toInt().also { require(it in PACE_MINUTES) },
                Pace.valueOf(parts[4]),
                parts[5].toLong(),
            )
        }.getOrNull()
    }
}

fun Walk.note(now: Long) = WalkNote(startedClock, day, rounds, paceMinutes, first, elapsed(now))

/** What to do with a [WalkNote] that is still there when Iku opens, which means that the walk never ended. */
enum class Found {
    /** It lasted under a minute, so nobody misses it. */
    DROP,

    /** Nobody can know what happened after the note was written, so the walk waits there, paused. */
    WAIT,

    /** It was walked to its end, or its day is over. */
    SAVE,
}

fun WalkNote.found(today: LocalDate): Found {
    val total = rounds * 2 * paceMinutes * MINUTE_MS
    return when {
        walkedMs < MIN_LOGGED_MS -> Found.DROP
        walkedMs < total && today <= day -> Found.WAIT
        else -> Found.SAVE
    }
}

/** What Walk done shows, kept so that it is still there if Android closes Iku in between. */
data class DoneNote(
    val walk: WalkNote,
    /** Iku was stopped and found the walk again on a later day. */
    val foundLater: Boolean,
    /** This walk met the weekly goal. */
    val goalMet: Boolean,
    /** It is not shown after this day. */
    val shownOn: LocalDate,
) {
    fun encode(): String = listOf(walk.encode(), foundLater, goalMet, shownOn).joinToString("|")

    companion object {
        /** Null if this is not something [encode] made. */
        fun decode(text: String): DoneNote? = runCatching {
            val (walk, foundLater, goalMet, shownOn) = text.split("|")
            DoneNote(
                WalkNote.decode(walk)!!,
                foundLater.toBooleanStrict(),
                goalMet.toBooleanStrict(),
                LocalDate.parse(shownOn),
            )
        }.getOrNull()
    }
}
