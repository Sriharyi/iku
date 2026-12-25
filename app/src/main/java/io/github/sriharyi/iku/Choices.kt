package io.github.sriharyi.iku

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.WalkLength
import kotlin.reflect.KProperty

/** The walker's choices for the next walk: the only thing Iku saves. */
class Choices(context: Context) {
    private val prefs = context.getSharedPreferences("iku", Context.MODE_PRIVATE)

    var length by Saved(prefs, "length", WalkLength.entries, WalkLength.STANDARD)
    var first by Saved(prefs, "first", Pace.entries, Pace.SLOW)
    var style by Saved(prefs, "style", BuzzStyle.entries, BuzzStyle.CLASSIC)
}

/** One choice, shown on screen as soon as it changes and still there next time. */
private class Saved<T : Enum<T>>(
    private val prefs: SharedPreferences,
    private val key: String,
    options: List<T>,
    default: T,
) {
    private var value by mutableStateOf(options.find { it.name == prefs.getString(key, null) } ?: default)

    operator fun getValue(owner: Any?, property: KProperty<*>): T = value

    operator fun setValue(owner: Any?, property: KProperty<*>, new: T) {
        value = new
        prefs.edit { putString(key, new.name) }
    }
}
