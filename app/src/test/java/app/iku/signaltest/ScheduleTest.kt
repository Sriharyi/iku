package app.iku.signaltest

import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleTest {
    @Test
    fun thirtyMinuteWalkHasElevenSignalsThreeMinutesApart() {
        val signals = Schedule(rounds = 5, partMs = 180_000).signals
        assertEquals((0..10).map { it * 180_000L }, signals.map { it.atMs })
        assertEquals(
            List(5) { listOf(Signal.FAST, Signal.SLOW) }.flatten() + Signal.DONE,
            signals.map { it.signal },
        )
    }

    @Test
    fun signalCountsMatchTheSpec() {
        assertEquals(listOf(7, 11, 15), listOf(3, 5, 7).map { Schedule(it, 180_000).signals.size })
    }
}
