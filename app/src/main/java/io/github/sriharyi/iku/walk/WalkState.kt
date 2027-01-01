package io.github.sriharyi.iku.walk

import android.content.Context
import android.os.SystemClock
import io.github.sriharyi.iku.Choices
import io.github.sriharyi.iku.ThisPhone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/** What the app is doing now. Each one has its own screen; a paused walk is still [Active]. */
sealed interface WalkState {
    data object Ready : WalkState

    /** [found] means that Iku was stopped and this walk waits, paused. Nothing runs until it goes on. */
    data class Active(val walk: Walk, val found: Boolean = false) : WalkState

    /** The walk reached its end or was ended early. It is already saved, as [logged]. */
    data class Done(val note: DoneNote, val logged: LoggedWalk) : WalkState
}

/** The one place the service and the screens share. The service changes it and the screens show it. */
object WalkSession {
    private val current = MutableStateFlow<WalkState>(WalkState.Ready)
    val state: StateFlow<WalkState> = current

    /** True while a screen of Iku is in front of the walker. */
    var inFront = false

    internal fun set(state: WalkState) {
        current.value = state
    }

    fun closeDone(context: Context) {
        if (current.value !is WalkState.Done) return
        ThisPhone(context).forgetDone()
        current.value = WalkState.Ready
    }

    /** Call it each time Iku opens. It finds a walk that was stopped in the middle, or one that just ended. */
    fun open(context: Context) {
        val today = LocalDate.now()
        WalkLog.of(context).finishWeeks()
        val now = current.value
        if (now is WalkState.Done && now.note.shownOn != today) closeDone(context)
        if (now is WalkState.Active && !now.found) return
        if (now is WalkState.Done && now.note.shownOn == today) return

        val phone = ThisPhone(context)
        val note = phone.walk
        if (note != null) {
            val clock = SystemClock.elapsedRealtime()
            val walk = note.toWalk(clock, Choices.of(context).cues)
            current.value = when (note.found(today)) {
                Found.DROP -> WalkState.Ready.also { phone.walk = null }
                Found.WAIT -> WalkState.Active(walk, found = true)
                Found.SAVE -> save(context, walk, clock, foundLater = today > note.day)
            }
            return
        }
        val done = phone.done ?: return
        val logged = done.walk.toWalk(0, Choices.of(context).cues).logged(0)
        if (logged != null && done.shownOn == today) {
            current.value = WalkState.Done(done, logged)
        } else {
            phone.forgetDone()
        }
    }

    /**
     * Saves a walk that is over and returns what to show next. [foundLater] is only for a walk that Iku
     * found again on a later day, and not for one that simply went on past midnight.
     */
    internal fun save(context: Context, over: Walk, now: Long, foundLater: Boolean = false): WalkState {
        val phone = ThisPhone(context)
        val log = WalkLog.of(context)
        val note = over.note(now)
        val logged = over.logged(now)
        if (logged == null) {
            phone.endWalk(null)
            return WalkState.Ready
        }
        // The order matters. Wherever Iku is stopped here, the walk is found again under the same start
        // time, so it is never lost and never in the log twice.
        phone.walk = note
        log.add(logged)
        val today = LocalDate.now()
        val done = DoneNote(
            note, foundLater,
            goalMet = !foundLater &&
                metGoalWith(logged, log.walks.value, log.weeks.value, Choices.of(context).goal, today),
            shownOn = today,
        )
        phone.endWalk(done)
        return WalkState.Done(done, logged)
    }
}
