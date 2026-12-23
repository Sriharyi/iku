package app.iku.signaltest

enum class Signal(val label: String) {
    FAST("Walk fast"),
    SLOW("Walk slow"),
    DONE("Walk done"),
}

data class PlannedSignal(val atMs: Long, val signal: Signal)

/** Plain Kotlin, no Android: every signal's offset from the start, fast first and slow last. */
class Schedule(val rounds: Int, val partMs: Long) {
    val totalMs = rounds * 2 * partMs

    val signals: List<PlannedSignal> =
        (0 until rounds * 2).map {
            PlannedSignal(it * partMs, if (it % 2 == 0) Signal.FAST else Signal.SLOW)
        } + PlannedSignal(totalMs, Signal.DONE)
}
