package io.github.sriharyi.iku.walk

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/** What the app is doing now. Each one has its own screen; a paused walk is still [Active]. */
sealed interface WalkState {
    data object Ready : WalkState

    /** [found] means that Iku was stopped and this walk waits, paused. Nothing runs until it goes on. */
    data class Active(val walk: Walk, val found: Boolean = false) : WalkState

    /**
     * The walk reached its end or was ended early. It is already saved, as [logged]. [foundLater] means
     * that Iku was stopped and found the walk again on a later day.
     */
    data class Done(val walk: Walk, val logged: LoggedWalk, val foundLater: Boolean = false) : WalkState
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

    /** Looks for a walk that was stopped in the middle. Call it each time Iku opens. */
    fun findStoppedWalk(context: Context, style: BuzzStyle) {
        val now = current.value
        if (now is WalkState.Done || now is WalkState.Active && !now.found) return
        val notes = WalkNoteStore(context)
        val found = notes.read()?.reopen(LocalDate.now(), SystemClock.elapsedRealtime(), style) ?: return
        if (found is WalkState.Done) WalkLog.of(context).add(found.logged)
        if (found !is WalkState.Active) notes.clear()
        current.value = found
    }
}
