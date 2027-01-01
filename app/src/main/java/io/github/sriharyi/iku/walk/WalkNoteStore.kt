package io.github.sriharyi.iku.walk

import android.content.Context
import androidx.core.content.edit

/** Keeps the note about the walk that is going on. Each change is on the phone before it returns. */
class WalkNoteStore(context: Context) {
    // A file of its own: it is about this phone and this moment, so it should never move to a new phone.
    private val prefs = context.getSharedPreferences("this_phone", Context.MODE_PRIVATE)

    fun read(): WalkNote? = prefs.getString(KEY, null)?.let(WalkNote::decode)

    fun write(note: WalkNote) = prefs.edit(commit = true) { putString(KEY, note.encode()) }

    fun clear() = prefs.edit(commit = true) { remove(KEY) }

    private companion object {
        const val KEY = "walk"
    }
}
