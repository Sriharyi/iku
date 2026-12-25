package io.github.sriharyi.iku.walk

// The timing rules of a walk. Plain Kotlin with no Android code, so unit tests can cover all of it.

const val PART_MS = 3 * 60_000L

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
    /** Counted from 1. */
    val round: Int,
    val partLeftMs: Long,
    val totalLeftMs: Long,
)

/** The walks on offer. */
enum class WalkLength(val rounds: Int) {
    SHORT(3),
    STANDARD(5),
    LONG(7);

    val totalMs get() = rounds * 2 * PART_MS
    val minutes get() = (totalMs / 60_000).toInt()
}

/**
 * One walk: the walker's choices, when it started and how long it has been paused. Everything else is
 * worked out from those, so a late screen update or signal can never make the walk drift.
 *
 * Every `now` is in milliseconds from a clock that never jumps: `SystemClock.elapsedRealtime()`.
 */
data class Walk(
    val length: WalkLength,
    /** The pace of the first part. The two paces take turns after that. */
    val first: Pace,
    val style: BuzzStyle,
    val startedAt: Long,
    val pausedMs: Long = 0,
    val pausedAt: Long? = null,
) {
    val isPaused get() = pausedAt != null

    /** With two parts in every round, a walk always ends on the pace it did not start with. */
    val last get() = first.other

    /** Every signal, as an offset from the start: one for each part, then done. */
    val signals: List<PlannedSignal>
        get() = (0 until length.rounds * 2).map { PlannedSignal(it * PART_MS, paceOf(it).signal) } +
            PlannedSignal(length.totalMs, Signal.DONE)

    /** The pace of a part, counted from 0. */
    private fun paceOf(part: Int): Pace = if (part % 2 == 0) first else first.other

    fun elapsed(now: Long): Long = ((pausedAt ?: now) - startedAt - pausedMs).coerceIn(0, length.totalMs)

    fun pause(now: Long): Walk = if (isPaused) this else copy(pausedAt = now)

    fun resume(now: Long): Walk =
        if (pausedAt == null) this else copy(pausedMs = pausedMs + (now - pausedAt), pausedAt = null)

    fun progress(now: Long): Progress {
        val elapsed = elapsed(now)
        val part = (elapsed / PART_MS).toInt().coerceAtMost(length.rounds * 2 - 1)
        return Progress(
            pace = paceOf(part),
            round = part / 2 + 1,
            partLeftMs = (part + 1) * PART_MS - elapsed,
            totalLeftMs = length.totalMs - elapsed,
        )
    }

    /** Index in [signals] of the newest signal whose moment has come. */
    fun dueSignal(now: Long): Int = signals.indexOfLast { it.atMs <= elapsed(now) }

    /** How long until the signal at [index], if the walk is not paused before then. */
    fun msUntilSignal(index: Int, now: Long): Long =
        (signals[index].atMs - elapsed(now)).coerceAtLeast(0)
}
