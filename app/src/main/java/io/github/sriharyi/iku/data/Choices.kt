package io.github.sriharyi.iku.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.sriharyi.iku.logic.BuzzStyle
import io.github.sriharyi.iku.logic.Pace
import io.github.sriharyi.iku.logic.Walk
import io.github.sriharyi.iku.logic.WalkKind
import kotlin.reflect.KProperty

/** The walker's choices, shown on screen as soon as they change and still there next time. */
class Choices(context: Context) {
    private val prefs = context.getSharedPreferences("iku", Context.MODE_PRIVATE)
    private val saved = mutableListOf<Saved<*>>()

    init {
        // Until 1.2.0 there were three fixed lengths instead of a number of rounds.
        val rounds = when (prefs.getString("length", null)) {
            "SHORT" -> 3
            "STANDARD" -> 5
            "LONG" -> 7
            else -> null
        }
        if (rounds != null) prefs.edit { putString("rounds", rounds.toString()).remove("length") }
    }

    var kind by choice("kind", WalkKind.INTERVAL) { text -> WalkKind.entries.find { it.name == text } }
    var rounds by choice("rounds", 3) { it.toIntOrNull()?.takeIf { n -> n in Walk.ROUNDS } }
    var minutes by choice("minutes", 3) { it.toIntOrNull()?.takeIf { n -> n in Walk.MINUTES } }
    var first by choice("first", Pace.SLOW) { text -> Pace.entries.find { it.name == text } }
    var goal by choice("goal", 4) { it.toIntOrNull()?.takeIf { n -> n in GOALS } }
    var vibration by choice("vibration", true) { it.toBooleanStrictOrNull() }
    var sound by choice("sound", false) { it.toBooleanStrictOrNull() }
    var style by choice("style", BuzzStyle.SIMPLE) { text -> BuzzStyle.entries.find { it.name == text } }

    /** Whether the walker chose to walk without GPS. Iku does not ask again. */
    var askedLocation by Saved("askedLocation", false) { it.toBooleanStrictOrNull() }

    /** Set when a walk came back after the phone had stopped Iku, until the walker has seen the help. */
    var wasStopped by Saved("wasStopped", false) { it.toBooleanStrictOrNull() }

    /** For a backup file. */
    fun export(): Map<String, String> = saved.associate { it.key to it.text() }

    /** Takes over the choices in a backup file. Unknown or impossible ones are left as they are. */
    fun import(choices: Map<String, String>) = saved.forEach { choice -> choices[choice.key]?.let(choice::take) }

    private fun <T : Any> choice(key: String, default: T, read: (String) -> T?) =
        Saved(key, default, read).also { saved += it }

    private inner class Saved<T : Any>(val key: String, default: T, private val read: (String) -> T?) {
        private var value: T by mutableStateOf(prefs.text(key)?.let(read) ?: default)

        operator fun getValue(owner: Any?, property: KProperty<*>): T = value

        operator fun setValue(owner: Any?, property: KProperty<*>, new: T) {
            value = new
            prefs.edit { putString(key, text()) }
        }

        fun text(): String = (value as? Enum<*>)?.name ?: value.toString()

        fun take(text: String) {
            value = read(text) ?: return
            prefs.edit { putString(key, text()) }
        }
    }

    companion object {
        val GOALS = 1..7

        private fun SharedPreferences.text(key: String) = getString(key, null)
    }
}
