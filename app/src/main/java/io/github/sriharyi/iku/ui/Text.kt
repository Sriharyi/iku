package io.github.sriharyi.iku.ui

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.LoggedWalk
import io.github.sriharyi.iku.walk.MINUTE_MS
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.Week
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@get:StringRes
val Pace.label: Int
    get() = when (this) {
        Pace.FAST -> R.string.fast
        Pace.SLOW -> R.string.slow
    }

/** A buzz style in words and pictures. The pictures are in a box of 116 by 40. */
class StyleText(
    @get:StringRes val name: Int,
    @get:StringRes val slow: Int,
    @get:StringRes val fast: Int,
    val slowPicture: String,
    val fastPicture: String,
)

val BuzzStyle.text: StyleText
    get() = when (this) {
        BuzzStyle.SIMPLE -> StyleText(
            R.string.style_simple, R.string.style_simple_slow, R.string.style_simple_fast,
            "M7.0 32H109.00",
            "M7.0 32H13.80M37.8 20H53.00M77.0 8H103.40",
        )
        BuzzStyle.FOOTSTEPS -> StyleText(
            R.string.style_footsteps, R.string.style_footsteps_slow, R.string.style_footsteps_fast,
            "M6.3 20H6.32M58.0 20H58.01M109.7 20H109.70",
            "M6.3 20H6.32M26.4 20H26.42M46.5 20H46.52M66.6 20H66.63M86.7 20H86.73M106.8 20H106.83",
        )
        BuzzStyle.HEARTBEAT -> StyleText(
            R.string.style_heartbeat, R.string.style_heartbeat_slow, R.string.style_heartbeat_fast,
            "M6.3 20H6.32M20.7 20H20.68",
            "M6.3 20H6.32M20.7 20H20.68M50.8 20H50.83M65.2 20H65.19M95.3 20H95.34M109.7 20H109.70",
        )
        BuzzStyle.GEARS -> StyleText(
            R.string.style_gears, R.string.style_gears_slow, R.string.style_gears_fast,
            "M7.0 20H38.26M77.7 20H109.00",
            "M6.1 20H6.14M35.6 20H35.61M58.0 20H58.01M75.1 20H75.10M88.1 20H88.07",
        )
        BuzzStyle.WAVES -> StyleText(
            R.string.style_waves, R.string.style_waves_slow, R.string.style_waves_fast,
            "M7.0 34C32.5 34 32.5 8 58.0 8S83.5 34 109.0 34",
            "M7.0 34C11.5 34 11.5 8 16.0 8S20.5 34 25.0 34M45.5 34C50.0 34 50.0 8 54.5 8S59.0 34 63.5 34" +
                "M84.0 34C88.5 34 88.5 8 93.0 8S97.5 34 102.0 34",
        )
    }

/** Such as "3 of 4 days this week", or "5 days this week" after more days than the goal. */
fun weekText(resources: Resources, week: Week): String {
    val days = week.walkedOn.size
    return if (days > week.goal) {
        resources.getString(R.string.days_this_week, days)
    } else {
        resources.getQuantityString(R.plurals.days_of_goal, week.goal, days, week.goal)
    }
}

/** A date in the phone's own language, such as "4 Jan". [pattern] only says which parts it has. */
fun dateText(day: LocalDate, pattern: String, locale: Locale = Locale.getDefault()): String =
    day.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, pattern), locale))

/** A day, with its year if that is not this year. [weekday] is "EEE" to name the day too. */
fun dayText(day: LocalDate, today: LocalDate, weekday: String = ""): String =
    dateText(day, weekday + if (day.year == today.year) "dMMM" else "dMMMy")

/** Whole minutes only, so the app never says more than was walked. */
fun minutesIn(ms: Long) = (ms / MINUTE_MS).toInt()

val LoggedWalk.walkedMinutes get() = minutesIn(walkedMs)

/** How many rounds were walked, such as "3 rounds". After a walk that ended early only the full ones count. */
@Composable
fun roundsText(walk: LoggedWalk): String = when {
    !walk.endedEarly -> pluralStringResource(R.plurals.rounds, walk.rounds, walk.rounds)
    walk.roundsDone == 0 -> stringResource(R.string.part_of_a_round)
    else -> pluralStringResource(R.plurals.full_rounds, walk.roundsDone, walk.roundsDone)
}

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
