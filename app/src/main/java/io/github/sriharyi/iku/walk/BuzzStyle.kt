package io.github.sriharyi.iku.walk

/**
 * The buzz pairs on offer. In each pattern the numbers are buzz and gap lengths in ms, starting and
 * ending with a buzz. Change them to retune how a signal feels, but keep fast and slow easy to tell
 * apart through a pocket: by how many buzzes there are, how long they are, or how fast they come.
 */
enum class BuzzStyle(private val fast: LongArray, private val slow: LongArray) {
    CLASSIC(fast = even(5, buzz = 180, gap = 90), slow = even(2, buzz = 800, gap = 250)),
    FOOTSTEPS(fast = even(6, buzz = 150, gap = 200), slow = even(3, buzz = 150, gap = 750)),
    HEARTBEAT(
        fast = longArrayOf(180, 120, 180, 450, 180, 120, 180, 450, 180, 120, 180),
        slow = longArrayOf(180, 120, 180),
    ),
    GALLOP(
        fast = longArrayOf(130, 90, 130, 90, 500, 300, 130, 90, 130, 90, 500),
        slow = even(2, buzz = 1000, gap = 400),
    ),
    SPEED_CHANGE(
        fast = longArrayOf(130, 600, 130, 400, 130, 250, 130, 130, 130, 70, 130),
        slow = longArrayOf(130, 70, 130, 130, 130, 250, 130, 400, 130, 600, 130),
    ),
    COUNT(fast = even(2, buzz = 250, gap = 250), slow = even(1, buzz = 250, gap = 0)),
    SIMPLE(fast = even(2, buzz = 200, gap = 120), slow = even(1, buzz = 1000, gap = 0)),
    STRONG(fast = even(8, buzz = 180, gap = 90), slow = even(3, buzz = 800, gap = 250)),
    LONG_ALARM(fast = even(20, buzz = 150, gap = 100), slow = even(1, buzz = 3000, gap = 0));

    fun pattern(signal: Signal): LongArray = when (signal) {
        Signal.FAST -> fast
        Signal.SLOW -> slow
        Signal.DONE -> DONE
    }

    /** Fast, a clear break, then slow: for comparing styles. */
    val sample: LongArray get() = fast + SAMPLE_BREAK_MS + slow

    companion object {
        const val SAMPLE_BREAK_MS = 1_500L

        /** The same in every style, so "walk done" is learned once. */
        private val DONE = longArrayOf(300, 150, 300, 150, 300, 150, 1200)
    }
}

/** [count] equal buzzes with equal gaps between them. */
private fun even(count: Int, buzz: Long, gap: Long) =
    LongArray(count * 2 - 1) { if (it % 2 == 0) buzz else gap }
