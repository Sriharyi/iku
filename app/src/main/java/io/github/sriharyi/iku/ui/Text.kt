package io.github.sriharyi.iku.ui

import android.content.res.Resources
import androidx.annotation.StringRes
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.Pace
import java.util.Locale

@get:StringRes
val Pace.label: Int
    get() = when (this) {
        Pace.FAST -> R.string.walk_fast
        Pace.SLOW -> R.string.walk_slow
    }

/** Rounded up, so a part counts from 3:00 down to 0:01 and never sits on 0:00. */
private fun wholeSeconds(ms: Long) = ((ms + 999) / 1000).toInt()

fun clockText(ms: Long): String {
    val seconds = wholeSeconds(ms)
    return String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
}

/** The same time in words, for TalkBack. */
fun spokenTime(resources: Resources, ms: Long): String {
    val minutes = wholeSeconds(ms) / 60
    val seconds = wholeSeconds(ms) % 60
    return listOfNotNull(
        resources.getQuantityString(R.plurals.spoken_minutes, minutes, minutes).takeIf { minutes > 0 },
        resources.getQuantityString(R.plurals.spoken_seconds, seconds, seconds)
            .takeIf { seconds > 0 || minutes == 0 },
    ).joinToString(" ")
}
