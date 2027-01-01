package io.github.sriharyi.iku.walk

import java.time.LocalDate

// The timing rules of a walk. Plain Kotlin with no Android code, so unit tests can cover all of it.

const val MINUTE_MS = 60_000L

/** What the walker can choose from. */
val ROUNDS = 1..7
val PACE_MINUTES = 1..5

enum class Signal { FAST, SLOW, DONE }

enum class Pace(val signal: Signal) {
    SLOW(Signal.SLOW),
    FAST(Signal.FAST);

    val other get() = if (this == FAST) SLOW else FAST
}

data class PlannedSignal(val atMs: Long, val signal: Signal)

/** Where the walker is at one moment. */
data class Progress(
    /** Counted from 0. Every round has two parts, one for each pace. */
    val part: Int,
    val pace: Pace,
    /** The pace of the next part, or null in the last one. */
    val next: Pace?,
    val partLeftMs: Long,
    val totalLeftMs: Long,
    /** Rounds walked so far, such as 1.25. */
    val laps: Float,
) {
    /** Counted from 1. */
    val round get() = part / 2 + 1
}

/**
 * One walk: the walker's choices, when it started and how long it has been paused. Everything else is
 * worked out from those, so a late screen update or signal can never make the walk drift.
 *
 * Every `now` is in milliseconds from a clock that never jumps: `SystemClock.elapsedRealtime()`.
 */
data class Walk(
    val rounds: Int,
    /** How long each part lasts. */
    val paceMinutes: Int,
    /** The pace of the first part. The two paces take turns after that. */
    val first: Pace,
    val style: BuzzStyle,
    val startedAt: Long,
    /** The date and time it started, in milliseconds since 1970. The log knows the walk by it. */
    val startedClock: Long,
    /** The day it started, where the walker was. It stays the same in another time zone. */
    val day: LocalDate,
    val pausedMs: Long = 0,
    val pausedAt: Long? = null,
) {
    val isPaused get() = pausedAt != null

    val parts get() = rounds * 2
    val partMs get() = paceMinutes * MINUTE_MS
    val totalMs get() = parts * partMs

    /** With two parts in every round, a walk always ends on the pace it did not start with. */
    val last get() = first.other

    /** Every signal, as an offset from the start: one for each part, then done. */
    val signals: List<PlannedSignal>
        get() = (0 until parts).map { PlannedSignal(it * partMs, paceOf(it).signal) } +
            PlannedSignal(totalMs, Signal.DONE)

    /** The pace of a part, counted from 0. */
    private fun paceOf(part: Int): Pace = if (part % 2 == 0) first else first.other

    fun elapsed(now: Long): Long = ((pausedAt ?: now) - startedAt - pausedMs).coerceIn(0, totalMs)

    fun pause(now: Long): Walk = if (isPaused) this else copy(pausedAt = now)

    fun resume(now: Long): Walk =
        if (pausedAt == null) this else copy(pausedMs = pausedMs + (now - pausedAt), pausedAt = null)

    fun progress(now: Long): Progress = progressAfter(elapsed(now))

    /** Where the walker is after [walkedMs] of walking. */
    fun progressAfter(walkedMs: Long): Progress {
        val part = (walkedMs / partMs).toInt().coerceAtMost(parts - 1)
        return Progress(
            part = part,
            pace = paceOf(part),
            next = if (part == parts - 1) null else paceOf(part + 1),
            partLeftMs = (part + 1) * partMs - walkedMs,
            totalLeftMs = totalMs - walkedMs,
            laps = walkedMs.toFloat() / (2 * partMs),
        )
    }

    /** Index in [signals] of the newest signal whose moment has come. */
    fun dueSignal(now: Long): Int = signals.indexOfLast { it.atMs <= elapsed(now) }

    /** How long until the signal at [index], if the walk is not paused before then. */
    fun msUntilSignal(index: Int, now: Long): Long =
        (signals[index].atMs - elapsed(now)).coerceAtLeast(0)
}
