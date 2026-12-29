package io.github.sriharyi.iku.walk

import io.github.sriharyi.iku.logic.FreeStats
import io.github.sriharyi.iku.logic.Motion
import io.github.sriharyi.iku.logic.Route
import io.github.sriharyi.iku.logic.SavedWalk
import io.github.sriharyi.iku.logic.Walk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the app is doing now. */
sealed interface WalkState {
    data object Ready : WalkState

    /** An interval walk is on. A paused one is still [Interval]. */
    data class Interval(val walk: Walk) : WalkState

    /** A free walk is on. [stats] are from the moment [at], by the clock that never jumps. */
    data class Free(
        val stats: FreeStats,
        val at: Long,
        val startedClock: Long,
        val gps: GpsState,
        val route: Route,
    ) : WalkState {
        /** The numbers now. Between two GPS readings only the time goes on. */
        fun statsAt(now: Long): FreeStats {
            val since = (now - at).coerceAtLeast(0)
            return stats.copy(
                fullMs = stats.fullMs + since,
                walkedMs = stats.walkedMs + if (stats.motion == Motion.WALKING) since else 0,
            )
        }
    }

    /** The walk is over and already saved. [goalMet] if it was the one that met the weekly goal. */
    data class Done(val walk: SavedWalk, val goalMet: Boolean) : WalkState
}

enum class GpsState {
    ON,

    /** The walker chose to go without, or did not allow it. */
    NOT_ALLOWED,

    /** Location is switched off for the whole phone. */
    PHONE_OFF,
}

/** Something to tell the walker once. */
enum class Notice { TOO_SHORT, NOT_SAVED }

/** The one place the services and the screens share. The services change it and the screens show it. */
object WalkSession {
    private val current = MutableStateFlow<WalkState>(WalkState.Ready)
    val state: StateFlow<WalkState> = current
    val notice = MutableStateFlow<Notice?>(null)

    internal fun set(state: WalkState) {
        current.value = state
    }

    fun closeDone() {
        if (current.value is WalkState.Done) current.value = WalkState.Ready
    }
}
