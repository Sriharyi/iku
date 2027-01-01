package io.github.sriharyi.iku

import android.content.Context
import androidx.core.content.edit
import io.github.sriharyi.iku.walk.DoneNote
import io.github.sriharyi.iku.walk.WalkNote
import java.time.LocalDate

/**
 * What is only about this phone and this moment. It has a file of its own, because it should never move
 * to a new phone. Each change is on the phone before it returns.
 */
class ThisPhone(context: Context) {
    private val prefs = context.getSharedPreferences("this_phone", Context.MODE_PRIVATE)

    /** How far the walk is that is going on, or was when Iku was stopped. */
    var walk: WalkNote?
        get() = prefs.getString(WALK, null)?.let(WalkNote::decode)
        set(note) = put(WALK, note?.encode())

    /** The walk that just ended, until the walker presses Done. */
    val done: DoneNote? get() = prefs.getString(DONE, null)?.let(DoneNote::decode)

    /** The walk is over and saved. [done] is null if there is nothing to show. */
    fun endWalk(done: DoneNote?) = prefs.edit(commit = true) {
        remove(WALK)
        putString(DONE, done?.encode())
    }

    fun forgetDone() = put(DONE, null)

    /** The walker has answered the first screen, so it never comes back. */
    var firstOpenSeen: Boolean
        get() = prefs.getBoolean(FIRST_OPEN, false)
        set(seen) = prefs.edit(commit = true) { putBoolean(FIRST_OPEN, seen) }

    /** Android's own question about notifications was on screen. */
    var askedForNotifications: Boolean
        get() = prefs.getBoolean(ASKED, false)
        set(asked) = prefs.edit(commit = true) { putBoolean(ASKED, asked) }

    var lastCopy: LocalDate?
        get() = prefs.getString(LAST_COPY, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        set(day) = put(LAST_COPY, day?.toString())

    /** For Delete everything. What the walker was asked before is not asked again. */
    fun clear() = prefs.edit(commit = true) {
        remove(WALK)
        remove(DONE)
        remove(LAST_COPY)
    }

    private fun put(key: String, text: String?) = prefs.edit(commit = true) { putString(key, text) }

    private companion object {
        const val WALK = "walk"
        const val DONE = "done"
        const val FIRST_OPEN = "firstOpenSeen"
        const val ASKED = "askedForNotifications"
        const val LAST_COPY = "lastCopy"
    }
}
