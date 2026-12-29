package io.github.sriharyi.iku.logic

// The timing rules of an interval walk. Plain Kotlin with no Android code, so unit tests can cover all of it.

enum class Signal { FAST, SLOW, DONE }

enum class Pace(val signal: Signal) {
    SLOW(Signal.SLOW),
    FAST(Signal.FAST);

    val other get() = if (this == FAST) SLOW else FAST
}

data class PlannedSignal(val atMs: Long, val signal: Signal)

/** Where the walker is at one moment. */
data class Progress(
    val pace: Pace,
    /** The pace after this part, or null in the last one. */
    val next: Pace?,
    /** Counted from 1, like [part]. */
    val round: Int,
    val part: Int,
    val partLeftMs: Long,
    val totalLeftMs: Long,
    val walkedMs: Long,
)

/**
 * One interval walk: what the walker chose, when it started and how long it has been paused. Everything
 * else is worked out from those, so a late screen update or signal can never make the walk drift.
 *
 * Every `now` is in milliseconds from a clock that never jumps: `SystemClock.elapsedRealtime()`.
 */
data class Walk(
    /** Made once, at the start, so a walk can never be saved twice. */
    val id: String,
    val rounds: Int,
    /** How long each pace lasts. */
    val paceMs: Long,
    /** The pace of the first part. The two paces take turns after that. */
    val first: Pace,
    val startedAt: Long,
    /** The date and time it started, in milliseconds since 1970. */
    val startedClock: Long,
    /** The day it belongs to, in days since 1970, even if it ends after midnight or in another time zone. */
    val day: Long,
    val pausedMs: Long = 0,
    val pausedAt: Long? = null,
) {
    val isPaused get() = pausedAt != null
    val parts get() = rounds * 2
    val totalMs get() = parts * paceMs

    /** With two parts in every round, a walk always ends on the pace it did not start with. */
    val last get() = first.other

    /** Every signal, as an offset from the start: one for each part, then done. */
    val signals: List<PlannedSignal>
        get() = (0 until parts).map { PlannedSignal(it * paceMs, paceOf(it).signal) } +
            PlannedSignal(totalMs, Signal.DONE)

    /** The pace of a part, counted from 0. */
    fun paceOf(part: Int): Pace = if (part % 2 == 0) first else first.other

    fun elapsed(now: Long): Long = ((pausedAt ?: now) - startedAt - pausedMs).coerceIn(0, totalMs)

    fun pause(now: Long): Walk = if (isPaused) this else copy(pausedAt = now)

    fun resume(now: Long): Walk =
        if (pausedAt == null) this else copy(pausedMs = pausedMs + (now - pausedAt), pausedAt = null)

    fun progress(now: Long): Progress {
        val elapsed = elapsed(now)
        val part = (elapsed / paceMs).toInt().coerceAtMost(parts - 1)
        return Progress(
            pace = paceOf(part),
            next = if (part + 1 < parts) paceOf(part + 1) else null,
            round = part / 2 + 1,
            part = part + 1,
            partLeftMs = (part + 1) * paceMs - elapsed,
            totalLeftMs = totalMs - elapsed,
            walkedMs = elapsed,
        )
    }

    /** Index in [signals] of the newest signal whose moment has come. */
    fun dueSignal(now: Long): Int = signals.indexOfLast { it.atMs <= elapsed(now) }

    /** How long until the signal at [index], if the walk is not paused before then. */
    fun msUntilSignal(index: Int, now: Long): Long =
        (signals[index].atMs - elapsed(now)).coerceAtLeast(0)

    /**
     * This walk after the app was gone for a while. [seenAt] is when it was last known to be running.
     *
     * A short absence changes nothing: the time went on, and so did the walker. After a long one, or a
     * restart of the phone, there were no signals to follow, so it waits, paused, where it was last seen.
     */
    fun restored(seenAt: Long, sameBoot: Boolean, now: Long, clock: Long): Walk {
        if (sameBoot) {
            return if (isPaused || now - seenAt <= SHORT_ABSENCE_MS) this else copy(pausedAt = seenAt)
        }
        // The old clock ended with the restart, so the walk moves to the new one.
        val walked = elapsed(seenAt)
        val sinceStart = maxOf(clock - startedClock, walked)
        return copy(startedAt = now - sinceStart, pausedMs = sinceStart - walked, pausedAt = now)
    }

    /** This walk as it is saved if it ends now, or null if it was too short to keep. */
    fun saved(now: Long): SavedWalk? {
        val walked = elapsed(now)
        if (walked < MIN_SAVED_MS) return null
        // A finish that is noticed a moment late did not make the walk longer.
        val overrun = if (isPaused) 0 else (now - startedAt - pausedMs - totalMs).coerceAtLeast(0)
        return SavedWalk(
            id = id,
            kind = WalkKind.INTERVAL,
            startedClock = startedClock,
            day = day,
            walkedMs = walked,
            fullMs = (now - startedAt - overrun).coerceAtLeast(walked),
            rounds = rounds,
            roundsDone = (walked / (2 * paceMs)).toInt(),
            paceMs = paceMs,
            first = first,
        )
    }

    companion object {
        const val SHORT_ABSENCE_MS = 60_000L
        val ROUNDS = 1..7
        val MINUTES = 1..5
    }
}
