package io.github.sriharyi.iku.data

import android.content.Context
import androidx.core.content.edit
import io.github.sriharyi.iku.logic.Backup
import io.github.sriharyi.iku.logic.Pace
import io.github.sriharyi.iku.logic.Route
import io.github.sriharyi.iku.logic.SavedWalk
import io.github.sriharyi.iku.logic.WalkKind
import io.github.sriharyi.iku.logic.WeekResult
import io.github.sriharyi.iku.logic.Weeks
import io.github.sriharyi.iku.logic.readBackup
import io.github.sriharyi.iku.logic.resultsToSave
import io.github.sriharyi.iku.logic.toJson
import io.github.sriharyi.iku.logic.weeksOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The saved walks and what they add up to. All of it is read and changed on the main thread. */
class History(private val context: Context, private val store: Store, private val choices: Choices) {

    data class State(val walks: List<SavedWalk>, val results: List<WeekResult>)

    private val current = MutableStateFlow(State(emptyList(), emptyList()))
    val state: StateFlow<State> = current

    init {
        moveOldLog()
        refresh()
    }

    fun weeks(state: State = current.value, today: Long = today()): Weeks =
        weeksOf(state.walks, state.results, choices.goal, today)

    /** Reads the walks again and closes the weeks that have ended. Call it when a day may have passed. */
    fun refresh() {
        val walks = store.walks()
        val results = store.weeks()
        val new = resultsToSave(walks, results, choices.goal, today())
        if (new.isNotEmpty()) store.saveWeeks(new)
        current.value = State(walks, if (new.isEmpty()) results else store.weeks())
    }

    /** Finished weeks are closed first, with the goal they had. */
    fun changeGoal(goal: Int) {
        refresh()
        choices.goal = goal
    }

    /** Returns the deleted walk's route, which [restore] needs to bring it back. */
    fun delete(walk: SavedWalk): Route {
        // Closes finished weeks while the walk still counts.
        refresh()
        val route = store.route(walk.id)
        store.delete(walk.id)
        refresh()
        return route
    }

    fun restore(walk: SavedWalk, route: Route) {
        store.add(walk, route)
        refresh()
    }

    suspend fun backup(): String {
        val walks = current.value.walks
        val results = current.value.results
        val chosen = choices.export()
        return withContext(Dispatchers.IO) { Backup(walks.map { it to store.route(it.id) }, results, chosen).toJson() }
    }

    /** Adds the walks of a backup file to the ones here. Returns how many were new. */
    suspend fun import(text: String): Int {
        val backup = withContext(Dispatchers.Default) { readBackup(text) }
        // A phone that already has walks also has its own choices, and keeps them.
        val takeChoices = current.value.walks.isEmpty()
        refresh()
        val new = withContext(Dispatchers.IO) { store.merge(backup) }
        if (takeChoices) choices.import(backup.choices)
        refresh()
        return new
    }

    /** Until 1.2.0 the walks were in a small settings file. Their ids come from it, so moving twice adds nothing. */
    private fun moveOldLog() {
        val old = context.getSharedPreferences("walk_log", Context.MODE_PRIVATE)
        if (old.all.isEmpty()) return
        old.all.forEach { (key, value) -> readOldWalk(key, value)?.let { store.add(it, emptyList()) } }
        old.edit { clear() }
    }

    companion object {
        fun today(): Long = LocalDate.now().toEpochDay()

        internal fun readOldWalk(key: String, value: Any?): SavedWalk? {
            val started = key.toLongOrNull() ?: return null
            val numbers = (value as? String)?.split(",")?.map { it.toLongOrNull() ?: return null } ?: return null
            if (numbers.size != 4 || numbers[2] < 1) return null
            val (walked, planned, rounds, done) = numbers
            return SavedWalk(
                id = "log-$started",
                kind = WalkKind.INTERVAL,
                startedClock = started,
                day = Instant.ofEpochMilli(started).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay(),
                walkedMs = walked,
                fullMs = walked,
                rounds = rounds.toInt(),
                roundsDone = done.toInt(),
                paceMs = planned / rounds / 2,
                first = Pace.SLOW,
            )
        }
    }
}
