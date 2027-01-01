package io.github.sriharyi.iku.walk

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Every walk the walker has kept, newest first. It stays on the phone. */
class WalkLog private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("walk_log", Context.MODE_PRIVATE)
    private val saved = MutableStateFlow(
        prefs.all
            .mapNotNull { (key, value) -> (value as? String)?.let { LoggedWalk.decode(key, it) } }
            .sortedByDescending { it.startedAt },
    )
    val walks: StateFlow<List<LoggedWalk>> = saved

    /** Saves the walk before it returns. The same walk saved again takes the place of the first one. */
    fun add(walk: LoggedWalk) {
        prefs.edit(commit = true) { putString(walk.startedAt.toString(), walk.encode()) }
        saved.value = (saved.value.filter { it.startedAt != walk.startedAt } + walk)
            .sortedByDescending { it.startedAt }
    }

    fun delete(walk: LoggedWalk) {
        prefs.edit { remove(walk.startedAt.toString()) }
        saved.value -= walk
    }

    companion object {
        private var instance: WalkLog? = null

        /** The service and the screens share one log. Both call this on the main thread. */
        fun of(context: Context): WalkLog =
            instance ?: WalkLog(context.applicationContext).also { instance = it }
    }
}
