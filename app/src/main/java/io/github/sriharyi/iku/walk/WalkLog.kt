package io.github.sriharyi.iku.walk

import android.content.Context
import androidx.core.content.edit
import io.github.sriharyi.iku.Backup
import io.github.sriharyi.iku.Choices
import io.github.sriharyi.iku.addedTo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.time.ZoneId

/** Every walk the walker has kept, and how each week ended. It stays on the phone. */
class WalkLog private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("walk_log", Context.MODE_PRIVATE)
    private val choices = Choices.of(context)
    private val savedWalks: MutableStateFlow<List<LoggedWalk>>
    private val savedWeeks: MutableStateFlow<List<WeekResult>>

    init {
        val all = prefs.all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }
        val zone = ZoneId.systemDefault()
        savedWalks = MutableStateFlow(
            all.mapNotNull { (key, value) -> LoggedWalk.decode(key, value, zone) }.newestFirst(),
        )
        savedWeeks = MutableStateFlow(
            all.mapNotNull { (key, value) -> WeekResult.decode(key.removePrefix(WEEK), value) }
                .sortedBy { it.monday },
        )
    }

    /** Newest first. */
    val walks: StateFlow<List<LoggedWalk>> = savedWalks

    /** Every week that is over, oldest first. */
    val weeks: StateFlow<List<WeekResult>> = savedWeeks

    fun week(today: LocalDate = LocalDate.now()) = weekOf(walks.value, weeks.value, choices.goal, today)

    /** Writes down the weeks that are over by now. Call it before anything can change the goal or the walks. */
    fun finishWeeks() = save(walks.value)

    /** Saves the walk before it returns. The same walk saved again takes the place of the first one. */
    fun add(walk: LoggedWalk) {
        finishWeeks()
        save(walks.value.filter { it.startedAt != walk.startedAt } + walk)
    }

    fun delete(walk: LoggedWalk) {
        finishWeeks()
        save(walks.value - walk)
    }

    /** Adds what is in [copy] and not here yet, and returns how many walks that were. */
    fun restore(copy: Backup): Int {
        finishWeeks()
        val (walks, weeks) = copy.addedTo(walks.value, weeks.value)
        val added = walks.size - savedWalks.value.size
        save(walks, weeks)
        return added
    }

    fun clear() {
        prefs.edit(commit = true) { clear() }
        savedWalks.value = emptyList()
        savedWeeks.value = emptyList()
    }

    /** Everything goes to the phone in one write, so walks and weeks always fit together. */
    private fun save(walks: List<LoggedWalk>, weeks: List<WeekResult> = savedWeeks.value) {
        val finished = finishWeeks(weeks, walks, choices.goal, LocalDate.now())
        prefs.edit(commit = true) {
            (savedWalks.value - walks.toSet()).forEach { remove(it.startedAt.toString()) }
            walks.forEach { putString(it.startedAt.toString(), it.encode()) }
            finished.forEach { putString(WEEK + it.monday, it.encode()) }
        }
        savedWalks.value = walks.newestFirst()
        savedWeeks.value = finished
    }

    private fun List<LoggedWalk>.newestFirst() = sortedByDescending { it.startedAt }

    companion object {
        private const val WEEK = "week "
        private var instance: WalkLog? = null

        /** The service and the screens share one log. Both call this on the main thread. */
        fun of(context: Context): WalkLog =
            instance ?: WalkLog(context.applicationContext).also { instance = it }
    }
}
