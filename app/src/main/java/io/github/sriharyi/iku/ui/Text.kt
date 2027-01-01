package io.github.sriharyi.iku.ui

import android.content.res.Resources
import androidx.annotation.StringRes
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.LoggedWalk
import io.github.sriharyi.iku.walk.MINUTE_MS
import io.github.sriharyi.iku.walk.Pace
import java.util.Locale

@get:StringRes
val Pace.label: Int
    get() = when (this) {
        Pace.FAST -> R.string.fast
        Pace.SLOW -> R.string.slow
    }

/** A buzz style in words: its name, then what its fast and slow buzzes feel like. */
class StyleText(@get:StringRes val name: Int, @get:StringRes val fast: Int, @get:StringRes val slow: Int)

val BuzzStyle.text: StyleText
    get() = when (this) {
        BuzzStyle.CLASSIC ->
            StyleText(R.string.style_classic, R.string.style_classic_fast, R.string.style_classic_slow)
        BuzzStyle.FOOTSTEPS ->
            StyleText(R.string.style_footsteps, R.string.style_footsteps_fast, R.string.style_footsteps_slow)
        BuzzStyle.HEARTBEAT ->
            StyleText(R.string.style_heartbeat, R.string.style_heartbeat_fast, R.string.style_heartbeat_slow)
        BuzzStyle.GALLOP ->
            StyleText(R.string.style_gallop, R.string.style_gallop_fast, R.string.style_gallop_slow)
        BuzzStyle.SPEED_CHANGE ->
            StyleText(R.string.style_speed_change, R.string.style_speed_change_fast, R.string.style_speed_change_slow)
        BuzzStyle.COUNT ->
            StyleText(R.string.style_count, R.string.style_count_fast, R.string.style_count_slow)
        BuzzStyle.SIMPLE ->
            StyleText(R.string.style_simple, R.string.style_simple_fast, R.string.style_simple_slow)
        BuzzStyle.STRONG ->
            StyleText(R.string.style_strong, R.string.style_strong_fast, R.string.style_strong_slow)
        BuzzStyle.LONG_ALARM ->
            StyleText(R.string.style_long_alarm, R.string.style_long_alarm_fast, R.string.style_long_alarm_slow)
    }

/** Whole minutes only, so the app never says more than was walked. */
fun minutesIn(ms: Long) = (ms / MINUTE_MS).toInt()

val LoggedWalk.walkedMinutes get() = minutesIn(walkedMs)
val LoggedWalk.plannedMinutes get() = minutesIn(plannedMs)

/** Rounded up, so a part counts from 3:00 down to 0:01 and never sits on 0:00. */
fun wholeSeconds(ms: Long) = ((ms + 999) / 1000).toInt()

fun clockText(ms: Long): String {
    val seconds = wholeSeconds(ms)
    return String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
}

/** The same time in words, for TalkBack. */
fun spokenTime(resources: Resources, ms: Long): String {
    val minutes = wholeSeconds(ms) / 60
    val seconds = wholeSeconds(ms) % 60
    return listOfNotNull(
        resources.getQuantityString(R.plurals.minutes, minutes, minutes).takeIf { minutes > 0 },
        resources.getQuantityString(R.plurals.seconds, seconds, seconds)
            .takeIf { seconds > 0 || minutes == 0 },
    ).joinToString(" ")
}
