package io.github.sriharyi.iku.walk

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the app is doing now. Each one has its own screen; a paused walk is still [Active]. */
sealed interface WalkState {
    data object Ready : WalkState
    data class Active(val walk: Walk) : WalkState

    /** The walk reached its end or was ended early. It is already saved, as [logged]. */
    data class Done(val walk: Walk, val logged: LoggedWalk) : WalkState
}

/** The one place the service and the screens share. The service changes it and the screens show it. */
object WalkSession {
    private val current = MutableStateFlow<WalkState>(WalkState.Ready)
    val state: StateFlow<WalkState> = current

    internal fun set(state: WalkState) {
        current.value = state
    }

    fun closeDone() {
        if (current.value is WalkState.Done) current.value = WalkState.Ready
    }
}
