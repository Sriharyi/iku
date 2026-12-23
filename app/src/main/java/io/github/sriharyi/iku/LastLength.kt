package io.github.sriharyi.iku

import android.content.Context
import androidx.core.content.edit
import io.github.sriharyi.iku.walk.WalkLength

/** The last walk length chosen: the only thing Iku saves. */
class LastLength(context: Context) {
    private val prefs = context.getSharedPreferences("iku", Context.MODE_PRIVATE)

    var value: WalkLength
        get() = WalkLength.entries.find { it.name == prefs.getString("length", null) } ?: WalkLength.STANDARD
        set(length) = prefs.edit { putString("length", length.name) }
}
