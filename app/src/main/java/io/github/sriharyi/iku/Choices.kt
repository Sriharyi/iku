package io.github.sriharyi.iku

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.Cues
import io.github.sriharyi.iku.walk.GOALS
import io.github.sriharyi.iku.walk.PACE_MINUTES
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.ROUNDS
import kotlin.reflect.KProperty

/** One thing to choose: its name on the phone and in a copy, and what it is [atFirst]. */
class Choice<T : Any>(val key: String, val atFirst: T, private val parse: (String) -> T?) {
    /** What was saved, or what it is at first if that makes no sense. */
    fun read(saved: String?): T = saved?.let(parse) ?: atFirst

    fun accepts(saved: String) = parse(saved) != null

    companion object {
        val ROUNDS_TO_WALK = Choice("rounds", 5) { it.toIntOrNull()?.takeIf(ROUNDS::contains) }
        val MINUTES = Choice("paceMinutes", 3) { it.toIntOrNull()?.takeIf(PACE_MINUTES::contains) }
        val FIRST = Choice("first", Pace.SLOW) { Pace.entries.find { pace -> pace.name == it } }
        val GOAL = Choice("goal", 4) { it.toIntOrNull()?.takeIf(GOALS::contains) }
        val VIBRATION = Choice("vibration", true, String::toBooleanStrictOrNull)
        val SOUND = Choice("sound", false, String::toBooleanStrictOrNull)

        // Until 1.2.0 there were nine styles. Whoever had one that is gone gets Simple.
        val STYLE = Choice("style", BuzzStyle.SIMPLE) { BuzzStyle.entries.find { style -> style.name == it } }

        val ALL = listOf(ROUNDS_TO_WALK, MINUTES, FIRST, GOAL, VIBRATION, SOUND, STYLE)
    }
}

/** The walker's choices, kept for next time. */
class Choices private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("iku", Context.MODE_PRIVATE)

    init {
        // Until 1.2.0 there were three lengths to choose from. Whoever picked one keeps it, as rounds.
        val length = prefs.getString(OLD_LENGTH, null)
        if (length != null) {
            prefs.edit {
                if (!prefs.contains(Choice.ROUNDS_TO_WALK.key)) {
                    putString(Choice.ROUNDS_TO_WALK.key, roundsOf(length).toString())
                }
                remove(OLD_LENGTH)
            }
        }
    }

    private val saved = Choice.ALL.associateWith { Saved(prefs, it) }

    var rounds by of(Choice.ROUNDS_TO_WALK)
    var paceMinutes by of(Choice.MINUTES)
    var first by of(Choice.FIRST)
    var goal by of(Choice.GOAL)
    var vibration by of(Choice.VIBRATION)
    var sound by of(Choice.SOUND)
    var style by of(Choice.STYLE)

    val cues get() = Cues(style, vibration, sound)

    @Suppress("UNCHECKED_CAST") // Each choice was put in the map together with its own type.
    private fun <T : Any> of(choice: Choice<T>) = saved.getValue(choice) as Saved<T>

    /** Every choice as text, for a copy. */
    fun all(): Map<String, String> = saved.values.associate { it.choice.key to it.text }

    fun restore(copy: Map<String, String>) {
        prefs.edit(commit = true) {
            Choice.ALL.forEach { choice -> copy[choice.key]?.let { putString(choice.key, it) } }
        }
        saved.values.forEach { it.reload() }
    }

    /** Puts every choice back to how it was at first. */
    fun clear() {
        prefs.edit(commit = true) { clear() }
        saved.values.forEach { it.reload() }
    }

    companion object {
        private const val OLD_LENGTH = "length"
        private var instance: Choices? = null

        /** The service and the screens share them. Both call this on the main thread. */
        fun of(context: Context): Choices =
            instance ?: Choices(context.applicationContext).also { instance = it }

        internal fun roundsOf(oldLength: String) = when (oldLength) {
            "SHORT" -> 3
            "LONG" -> 7
            else -> 5
        }
    }
}

/** One choice, shown on screen as soon as it changes. */
private class Saved<T : Any>(private val prefs: SharedPreferences, val choice: Choice<T>) {
    private var value by mutableStateOf(read())

    val text get() = value.toString()

    private fun read() = choice.read(prefs.getString(choice.key, null))

    fun reload() {
        value = read()
    }

    operator fun getValue(owner: Any?, property: KProperty<*>): T = value

    operator fun setValue(owner: Any?, property: KProperty<*>, new: T) {
        value = new
        // The name of a choice such as SLOW, a number, or true or false.
        prefs.edit { putString(choice.key, new.toString()) }
    }
}
