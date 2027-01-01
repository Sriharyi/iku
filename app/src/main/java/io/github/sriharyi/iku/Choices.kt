package io.github.sriharyi.iku

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.PACE_MINUTES
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.ROUNDS
import kotlin.reflect.KProperty

/** The walker's choices for the next walk. */
class Choices(context: Context) {
    private val prefs = context.getSharedPreferences("iku", Context.MODE_PRIVATE)

    var rounds by Saved(prefs, "rounds", { savedRounds(it, oldLength = prefs.getString("length", null)) })
    var paceMinutes by Saved(prefs, "paceMinutes", { it?.toIntOrNull()?.takeIf(PACE_MINUTES::contains) ?: 3 })
    var first by Saved(prefs, "first", { Pace.entries.find { pace -> pace.name == it } ?: Pace.SLOW })
    var style by Saved(prefs, "style", { BuzzStyle.entries.find { style -> style.name == it } ?: BuzzStyle.CLASSIC })
}

/** Until 1.2.0 there were three lengths to choose from. Whoever picked one keeps it, as rounds. */
internal fun savedRounds(rounds: String?, oldLength: String?): Int =
    rounds?.toIntOrNull()?.takeIf(ROUNDS::contains) ?: when (oldLength) {
        "SHORT" -> 3
        "LONG" -> 7
        else -> 5
    }

/** One choice, shown on screen as soon as it changes and still there next time. */
private class Saved<T>(
    private val prefs: SharedPreferences,
    private val key: String,
    /** Turns what was saved into a choice. It gets null the first time. */
    read: (String?) -> T,
) {
    private var value by mutableStateOf(read(prefs.getString(key, null)))

    operator fun getValue(owner: Any?, property: KProperty<*>): T = value

    operator fun setValue(owner: Any?, property: KProperty<*>, new: T) {
        value = new
        // The name of a choice such as SLOW, or a number.
        prefs.edit { putString(key, new.toString()) }
    }
}
